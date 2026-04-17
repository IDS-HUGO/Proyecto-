package compilador;

import java.util.ArrayList;
import java.util.List;

final class IRInstruction {
    final String op;
    final String arg1;
    final String arg2;
    final String resultado;

    IRInstruction(String op, String arg1, String arg2, String resultado) {
        this.op = op;
        this.arg1 = arg1;
        this.arg2 = arg2;
        this.resultado = resultado;
    }

    @Override
    public String toString() {
        if ("LABEL".equals(op)) {
            return resultado + ":";
        }
        return switch (op) {
            case "DECL" -> "DECL " + nullSafe(resultado) + " : " + nullSafe(arg1) + " " + nullSafe(arg2);
            case "MOV" -> nullSafe(resultado) + " = " + nullSafe(arg1);
            case "PRINT" -> "PRINT " + nullSafe(arg1);
            case "JMP" -> "GOTO " + nullSafe(resultado);
            case "JZ" -> "IF_FALSE " + nullSafe(arg1) + " GOTO " + nullSafe(resultado);
            case "JNZ" -> "IF " + nullSafe(arg1) + " GOTO " + nullSafe(resultado);
            case "+", "-", "*", "/", "<", "<=", ">", ">=", "==", "!=", "&&", "||" ->
                nullSafe(resultado) + " = " + nullSafe(arg1) + " " + op + " " + nullSafe(arg2);
            case "UNARY_-" -> nullSafe(resultado) + " = -" + nullSafe(arg1);
            case "UNARY_!" -> nullSafe(resultado) + " = !" + nullSafe(arg1);
            default -> op + " " + nullSafe(arg1) + " " + nullSafe(arg2) + " " + nullSafe(resultado);
        };
    }

    private String nullSafe(String value) {
        return value == null ? "_" : value;
    }
}

final class IRPrograma {
    final List<IRInstruction> instrucciones = new ArrayList<>();
}

final class IRGenerator {
    private final IRPrograma ir = new IRPrograma();
    private int temporales;
    private int etiquetas;
    private final List<String> pilasBreak = new ArrayList<>();

    IRPrograma generar(Programa programa) {
        emitirBloque(programa.bloque);
        return ir;
    }

    private void emitirBloque(Bloque bloque) {
        for (Sentencia sentencia : bloque.sentencias) {
            emitirSentencia(sentencia);
        }
    }

    private void emitirSentencia(Sentencia sentencia) {
        if (sentencia instanceof Bloque bloque) {
            emitirBloque(bloque);
            return;
        }
        if (sentencia instanceof Declaracion declaracion) {
            ir.instrucciones.add(new IRInstruction("DECL", declaracion.tipo.name(), declaracion.constante ? "CONST" : "VAR", declaracion.nombre));
            if (declaracion.inicializador != null) {
                String valor = emitirExpresion(declaracion.inicializador);
                ir.instrucciones.add(new IRInstruction("MOV", valor, null, declaracion.nombre));
            }
            return;
        }
        if (sentencia instanceof Asignacion asignacion) {
            String valor = emitirExpresion(asignacion.expresion);
            ir.instrucciones.add(new IRInstruction("MOV", valor, null, asignacion.nombre));
            return;
        }
        if (sentencia instanceof Imprimir imprimir) {
            String valor = emitirExpresion(imprimir.expresion);
            ir.instrucciones.add(new IRInstruction("PRINT", valor, null, null));
            return;
        }
        if (sentencia instanceof Si si) {
            String etiquetaSino = nuevaEtiqueta();
            String etiquetaFin = nuevaEtiqueta();
            String cond = emitirExpresion(si.condicion);
            ir.instrucciones.add(new IRInstruction("JZ", cond, null, etiquetaSino));
            emitirSentencia(si.entonces);
            ir.instrucciones.add(new IRInstruction("JMP", null, null, etiquetaFin));
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, etiquetaSino));
            if (si.sino != null) {
                emitirSentencia(si.sino);
            }
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, etiquetaFin));
            return;
        }
        if (sentencia instanceof Mientras mientras) {
            String etiquetaInicio = nuevaEtiqueta();
            String etiquetaFin = nuevaEtiqueta();
            pilasBreak.add(etiquetaFin);
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, etiquetaInicio));
            String cond = emitirExpresion(mientras.condicion);
            ir.instrucciones.add(new IRInstruction("JZ", cond, null, etiquetaFin));
            emitirSentencia(mientras.cuerpo);
            ir.instrucciones.add(new IRInstruction("JMP", null, null, etiquetaInicio));
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, etiquetaFin));
            pilasBreak.remove(pilasBreak.size() - 1);
            return;
        }
        if (sentencia instanceof HacerMientras hacerMientras) {
            String etiquetaInicio = nuevaEtiqueta();
            String etiquetaFin = nuevaEtiqueta();
            pilasBreak.add(etiquetaFin);
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, etiquetaInicio));
            emitirSentencia(hacerMientras.cuerpo);
            String cond = emitirExpresion(hacerMientras.condicion);
            ir.instrucciones.add(new IRInstruction("JNZ", cond, null, etiquetaInicio));
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, etiquetaFin));
            pilasBreak.remove(pilasBreak.size() - 1);
            return;
        }
        if (sentencia instanceof Para para) {
            String etiquetaInicio = nuevaEtiqueta();
            String etiquetaFin = nuevaEtiqueta();
            pilasBreak.add(etiquetaFin);
            if (para.inicializacion != null) {
                emitirSentencia(para.inicializacion);
            }
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, etiquetaInicio));
            if (para.condicion != null) {
                String cond = emitirExpresion(para.condicion);
                ir.instrucciones.add(new IRInstruction("JZ", cond, null, etiquetaFin));
            }
            emitirSentencia(para.cuerpo);
            if (para.actualizacion != null) {
                emitirSentencia(para.actualizacion);
            }
            ir.instrucciones.add(new IRInstruction("JMP", null, null, etiquetaInicio));
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, etiquetaFin));
            pilasBreak.remove(pilasBreak.size() - 1);
            return;
        }
        if (sentencia instanceof Segun segun) {
            String valorControl = emitirExpresion(segun.expresion);
            String etiquetaFin = nuevaEtiqueta();
            pilasBreak.add(etiquetaFin);
            String etiquetaDefecto = segun.defecto == null ? etiquetaFin : nuevaEtiqueta();
            List<String> etiquetasCasos = new ArrayList<>();
            for (Caso ignored : segun.casos) {
                etiquetasCasos.add(nuevaEtiqueta());
            }
            for (int i = 0; i < segun.casos.size(); i++) {
                Caso caso = segun.casos.get(i);
                String t = nuevoTemporal();
                ir.instrucciones.add(new IRInstruction("==", valorControl, literalComoCadena(caso.valor), t));
                ir.instrucciones.add(new IRInstruction("JNZ", t, null, etiquetasCasos.get(i)));
            }
            ir.instrucciones.add(new IRInstruction("JMP", null, null, etiquetaDefecto));
            for (int i = 0; i < segun.casos.size(); i++) {
                Caso caso = segun.casos.get(i);
                ir.instrucciones.add(new IRInstruction("LABEL", null, null, etiquetasCasos.get(i)));
                for (Sentencia interna : caso.sentencias) {
                    if (interna instanceof Romper) {
                        ir.instrucciones.add(new IRInstruction("JMP", null, null, etiquetaFin));
                    } else {
                        emitirSentencia(interna);
                    }
                }
            }
            if (segun.defecto != null) {
                ir.instrucciones.add(new IRInstruction("LABEL", null, null, etiquetaDefecto));
                emitirBloque(segun.defecto);
            }
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, etiquetaFin));
            pilasBreak.remove(pilasBreak.size() - 1);
            return;
        }
        if (sentencia instanceof Romper) {
            if (pilasBreak.isEmpty()) {
                throw new CompilerException("IR", 0, 0, "'romper' fuera de ciclo o segun");
            }
            ir.instrucciones.add(new IRInstruction("JMP", null, null, pilasBreak.get(pilasBreak.size() - 1)));
        }
    }

    private String emitirExpresion(Expresion expresion) {
        if (expresion instanceof Literal literal) {
            return literalComoCadena(literal);
        }
        if (expresion instanceof Variable variable) {
            return variable.nombre;
        }
        if (expresion instanceof Unary unary) {
            String op = emitirExpresion(unary.expresion);
            String t = nuevoTemporal();
            ir.instrucciones.add(new IRInstruction("UNARY_" + unary.operador, op, null, t));
            return t;
        }
        if (expresion instanceof Binaria binaria) {
            String izq = emitirExpresion(binaria.izquierda);
            String der = emitirExpresion(binaria.derecha);
            String t = nuevoTemporal();
            ir.instrucciones.add(new IRInstruction(binaria.operador, izq, der, t));
            return t;
        }
        throw new CompilerException("IR", 0, 0, "Expresion no soportada");
    }

    private String literalComoCadena(Literal literal) {
        if (literal.tipo == TipoDato.TEXTO) {
            return '"' + literal.valor.toString().replace("\"", "\\\"") + '"';
        }
        return String.valueOf(literal.valor);
    }

    private String nuevoTemporal() {
        return "T" + ++temporales;
    }

    private String nuevaEtiqueta() {
        return "L" + ++etiquetas;
    }
}


