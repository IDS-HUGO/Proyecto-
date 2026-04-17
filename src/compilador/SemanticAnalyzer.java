package compilador;

import java.util.HashMap;
import java.util.Map;

final class SemanticAnalyzer {
    private final Map<String, Simbolo> simbolos = new HashMap<>();
    private int nivelLoop;
    private int nivelSwitch;

    void analizar(Programa programa) {
        analizarBloque(programa.bloque);
    }

    private void analizarBloque(Bloque bloque) {
        for (Sentencia sentencia : bloque.sentencias) {
            analizarSentencia(sentencia);
        }
    }

    private void analizarSentencia(Sentencia sentencia) {
        if (sentencia instanceof Bloque bloque) {
            analizarBloque(bloque);
            return;
        }
        if (sentencia instanceof Declaracion declaracion) {
            if (simbolos.containsKey(declaracion.nombre)) {
                error("La variable '" + declaracion.nombre + "' ya fue declarada");
            }
            if (declaracion.inicializador != null) {
                TipoDato tipoExpresion = tipoExpresion(declaracion.inicializador);
                if (!compatible(declaracion.tipo, tipoExpresion)) {
                    error("Tipos incompatibles en declaracion de '" + declaracion.nombre + "'");
                }
            }
            simbolos.put(declaracion.nombre, new Simbolo(declaracion.tipo, declaracion.constante));
            return;
        }
        if (sentencia instanceof Asignacion asignacion) {
            Simbolo simbolo = simbolos.get(asignacion.nombre);
            if (simbolo == null) {
                error("La variable '" + asignacion.nombre + "' no fue declarada");
            }
            if (simbolo.constante) {
                error("No se puede asignar a la constante '" + asignacion.nombre + "'");
            }
            TipoDato tipoExpresion = tipoExpresion(asignacion.expresion);
            if (!compatible(simbolo.tipo, tipoExpresion)) {
                error("Tipos incompatibles en asignacion a '" + asignacion.nombre + "'");
            }
            return;
        }
        if (sentencia instanceof Imprimir imprimir) {
            tipoExpresion(imprimir.expresion);
            return;
        }
        if (sentencia instanceof Si si) {
            validarBooleano(tipoExpresion(si.condicion), "La condicion de 'si' debe ser booleana");
            analizarSentencia(si.entonces);
            if (si.sino != null) {
                analizarSentencia(si.sino);
            }
            return;
        }
        if (sentencia instanceof Mientras mientras) {
            validarBooleano(tipoExpresion(mientras.condicion), "La condicion de 'mientras' debe ser booleana");
            nivelLoop++;
            analizarSentencia(mientras.cuerpo);
            nivelLoop--;
            return;
        }
        if (sentencia instanceof HacerMientras hacerMientras) {
            nivelLoop++;
            analizarSentencia(hacerMientras.cuerpo);
            nivelLoop--;
            validarBooleano(tipoExpresion(hacerMientras.condicion), "La condicion de 'hacer-mientras' debe ser booleana");
            return;
        }
        if (sentencia instanceof Para para) {
            if (para.inicializacion != null) {
                analizarSentencia(para.inicializacion);
            }
            if (para.condicion != null) {
                validarBooleano(tipoExpresion(para.condicion), "La condicion de 'para' debe ser booleana");
            }
            if (para.actualizacion != null) {
                analizarSentencia(para.actualizacion);
            }
            nivelLoop++;
            analizarSentencia(para.cuerpo);
            nivelLoop--;
            return;
        }
        if (sentencia instanceof Segun segun) {
            TipoDato tipoControl = tipoExpresion(segun.expresion);
            Map<String, Boolean> casosVistos = new HashMap<>();
            nivelSwitch++;
            for (Caso caso : segun.casos) {
                TipoDato tipoCaso = caso.valor.tipo;
                if (!compatible(tipoControl, tipoCaso)) {
                    error("Tipo incompatible en caso de 'segun'");
                }
                String llaveCaso = String.valueOf(caso.valor.valor);
                if (casosVistos.containsKey(llaveCaso)) {
                    error("Caso duplicado en 'segun': " + llaveCaso);
                }
                casosVistos.put(llaveCaso, true);
                for (Sentencia interna : caso.sentencias) {
                    analizarSentencia(interna);
                }
            }
            if (segun.defecto != null) {
                analizarBloque(segun.defecto);
            }
            nivelSwitch--;
            return;
        }
        if (sentencia instanceof Romper) {
            if (nivelLoop == 0 && nivelSwitch == 0) {
                error("'romper' solo puede usarse dentro de 'mientras', 'hacer-mientras', 'para' o 'segun'");
            }
            return;
        }
    }

    private TipoDato tipoExpresion(Expresion expresion) {
        if (expresion instanceof Literal literal) {
            return literal.tipo;
        }
        if (expresion instanceof Variable variable) {
            Simbolo simbolo = simbolos.get(variable.nombre);
            if (simbolo == null) {
                error("La variable '" + variable.nombre + "' no fue declarada");
            }
            return simbolo.tipo;
        }
        if (expresion instanceof Unary unary) {
            TipoDato tipo = tipoExpresion(unary.expresion);
            if ("-".equals(unary.operador) && !tipo.esNumerico()) {
                error("El operador '-' requiere un tipo numerico");
            }
            if ("!".equals(unary.operador)) {
                validarBooleano(tipo, "El operador '!' requiere operando booleano");
                return TipoDato.BOOLEANO;
            }
            return tipo;
        }
        if (expresion instanceof Binaria binaria) {
            TipoDato izq = tipoExpresion(binaria.izquierda);
            TipoDato der = tipoExpresion(binaria.derecha);
            return switch (binaria.operador) {
                case "+" -> {
                    if (izq == TipoDato.TEXTO || der == TipoDato.TEXTO) {
                        yield TipoDato.TEXTO;
                    }
                    validarNumericos(izq, der, "+");
                    yield promover(izq, der);
                }
                case "-", "*", "/" -> {
                    validarNumericos(izq, der, binaria.operador);
                    yield promover(izq, der);
                }
                case "<", "<=", ">", ">=" -> {
                    validarNumericos(izq, der, binaria.operador);
                    yield TipoDato.BOOLEANO;
                }
                case "==", "!=" -> {
                    if (!compatible(izq, der) && !compatible(der, izq)) {
                        error("Comparacion entre tipos incompatibles");
                    }
                    yield TipoDato.BOOLEANO;
                }
                case "&&", "||" -> {
                    validarBooleano(izq, "El operador '" + binaria.operador + "' requiere operandos booleanos");
                    validarBooleano(der, "El operador '" + binaria.operador + "' requiere operandos booleanos");
                    yield TipoDato.BOOLEANO;
                }
                default -> throw new CompilerException("Semantico", 0, 0, "Operador no soportado: " + binaria.operador);
            };
        }
        throw new CompilerException("Semantico", 0, 0, "Expresion no soportada");
    }

    private void validarNumericos(TipoDato izquierda, TipoDato derecha, String operador) {
        if (!izquierda.esNumerico() || !derecha.esNumerico()) {
            error("El operador '" + operador + "' requiere operandos numericos");
        }
    }

    private void validarBooleano(TipoDato tipo, String mensaje) {
        if (tipo != TipoDato.BOOLEANO) {
            error(mensaje);
        }
    }

    private TipoDato promover(TipoDato izquierda, TipoDato derecha) {
        if (izquierda == TipoDato.DECIMAL || derecha == TipoDato.DECIMAL) {
            return TipoDato.DECIMAL;
        }
        return TipoDato.ENTERO;
    }

    private boolean compatible(TipoDato destino, TipoDato origen) {
        return destino == origen || (destino == TipoDato.DECIMAL && origen == TipoDato.ENTERO);
    }

    private void error(String mensaje) {
        throw new CompilerException("Semantico", 0, 0, mensaje);
    }

    // Métodos públicos para exportar información de la tabla de símbolos
    public java.util.Set<String> obtenerVariables() {
        return simbolos.keySet();
    }

    public String obtenerTipo(String variable) {
        Simbolo simbolo = simbolos.get(variable);
        return simbolo != null ? simbolo.tipo.toString() : null;
    }

    public boolean esConstante(String variable) {
        Simbolo simbolo = simbolos.get(variable);
        return simbolo != null && simbolo.constante;
    }

    private static final class Simbolo {
        final TipoDato tipo;
        final boolean constante;

        Simbolo(TipoDato tipo, boolean constante) {
            this.tipo = tipo;
            this.constante = constante;
        }
    }
}


