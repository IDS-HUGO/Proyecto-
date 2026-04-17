package compilador;

import java.util.HashMap;
import java.util.Map;

final class SemanticAnalyzer {
    private final Map<String, Simbolo> simbolos = new HashMap<>();
    private int nivelLoop;
    private int nivelSwitch;

    void analizar(Programa programa) { analizarBloque(programa.bloque); }

    private void analizarBloque(Bloque bloque) {
        for (Sentencia s : bloque.sentencias) analizarSentencia(s);
    }

    private void analizarSentencia(Sentencia sentencia) {
        if (sentencia instanceof Bloque b)          { analizarBloque(b); return; }

        if (sentencia instanceof Declaracion d) {
            if (simbolos.containsKey(d.nombre))
                error("La variable '" + d.nombre + "' ya fue declarada");
            if (d.inicializador != null) {
                TipoDato te = tipoExpresion(d.inicializador);
                // leer() puede devolver cualquier tipo; solo validamos si NO es leer
                if (!(d.inicializador instanceof LeerExpr) && !compatible(d.tipo, te))
                    error("Tipos incompatibles en declaracion de '" + d.nombre + "'");
            }
            simbolos.put(d.nombre, new Simbolo(d.tipo, d.constante));
            return;
        }

        if (sentencia instanceof Asignacion a) {
            Simbolo s = simbolos.get(a.nombre);
            if (s == null)     error("La variable '" + a.nombre + "' no fue declarada");
            if (s.constante)   error("No se puede asignar a la constante '" + a.nombre + "'");
            TipoDato te = tipoExpresion(a.expresion);
            if (!(a.expresion instanceof LeerExpr) && !compatible(s.tipo, te))
                error("Tipos incompatibles en asignacion a '" + a.nombre + "'");
            return;
        }

        if (sentencia instanceof Imprimir i) { tipoExpresion(i.expresion); return; }

        if (sentencia instanceof Si si) {
            validarBool(tipoExpresion(si.condicion), "La condicion de 'si' debe ser booleana");
            analizarSentencia(si.entonces);
            if (si.sino != null) analizarSentencia(si.sino);
            return;
        }

        if (sentencia instanceof Mientras m) {
            validarBool(tipoExpresion(m.condicion), "La condicion de 'mientras' debe ser booleana");
            nivelLoop++; analizarSentencia(m.cuerpo); nivelLoop--;
            return;
        }

        if (sentencia instanceof HacerMientras hm) {
            nivelLoop++; analizarSentencia(hm.cuerpo); nivelLoop--;
            validarBool(tipoExpresion(hm.condicion), "La condicion de 'hacer-mientras' debe ser booleana");
            return;
        }

        if (sentencia instanceof Para p) {
            if (p.inicializacion != null) analizarSentencia(p.inicializacion);
            if (p.condicion  != null) validarBool(tipoExpresion(p.condicion), "La condicion de 'para' debe ser booleana");
            if (p.actualizacion != null) analizarSentencia(p.actualizacion);
            nivelLoop++; analizarSentencia(p.cuerpo); nivelLoop--;
            return;
        }

        if (sentencia instanceof Segun seg) {
            TipoDato tc = tipoExpresion(seg.expresion);
            Map<String, Boolean> vistos = new HashMap<>();
            nivelSwitch++;
            for (Caso c : seg.casos) {
                if (!compatible(tc, c.valor.tipo)) error("Tipo incompatible en caso de 'segun'");
                String k = String.valueOf(c.valor.valor);
                if (vistos.containsKey(k)) error("Caso duplicado en 'segun': " + k);
                vistos.put(k, true);
                for (Sentencia in : c.sentencias) analizarSentencia(in);
            }
            if (seg.defecto != null) analizarBloque(seg.defecto);
            nivelSwitch--;
            return;
        }

        if (sentencia instanceof Romper) {
            if (nivelLoop == 0 && nivelSwitch == 0)
                error("'romper' solo puede usarse dentro de un ciclo o 'segun'");
        }
    }

    private TipoDato tipoExpresion(Expresion expresion) {
        if (expresion instanceof Literal l)   return l.tipo;
        if (expresion instanceof LeerExpr)    return TipoDato.TEXTO;  // NUEVO: leer() devuelve TEXTO por defecto

        if (expresion instanceof Variable v) {
            Simbolo s = simbolos.get(v.nombre);
            if (s == null) error("La variable '" + v.nombre + "' no fue declarada");
            return s.tipo;
        }

        if (expresion instanceof Unary u) {
            TipoDato t = tipoExpresion(u.expresion);
            if ("-".equals(u.operador) && !t.esNumerico()) error("El operador '-' requiere tipo numerico");
            if ("!".equals(u.operador)) { validarBool(t, "El operador '!' requiere operando booleano"); return TipoDato.BOOLEANO; }
            return t;
        }

        if (expresion instanceof Binaria b) {
            TipoDato iz = tipoExpresion(b.izquierda);
            TipoDato de = tipoExpresion(b.derecha);
            return switch (b.operador) {
                case "+" -> {
                    if (iz == TipoDato.TEXTO || de == TipoDato.TEXTO) yield TipoDato.TEXTO;
                    validarNums(iz, de, "+"); yield promover(iz, de);
                }
                case "-", "*", "/" -> { validarNums(iz, de, b.operador); yield promover(iz, de); }
                case "%" -> { validarNums(iz, de, "%"); yield TipoDato.ENTERO; }  // NUEVO
                case "<", "<=", ">", ">=" -> { validarNums(iz, de, b.operador); yield TipoDato.BOOLEANO; }
                case "==", "!=" -> {
                    if (!compatible(iz, de) && !compatible(de, iz)) error("Comparacion entre tipos incompatibles");
                    yield TipoDato.BOOLEANO;
                }
                case "&&", "||" -> {
                    validarBool(iz, "Operador '" + b.operador + "' requiere booleanos");
                    validarBool(de, "Operador '" + b.operador + "' requiere booleanos");
                    yield TipoDato.BOOLEANO;
                }
                default -> throw new CompilerException("Semantico", 0, 0, "Operador no soportado: " + b.operador);
            };
        }

        throw new CompilerException("Semantico", 0, 0, "Expresion no soportada");
    }

    private void validarNums(TipoDato i, TipoDato d, String op) {
        if (!i.esNumerico() || !d.esNumerico())
            error("El operador '" + op + "' requiere operandos numericos");
    }

    private void validarBool(TipoDato t, String msg) {
        if (t != TipoDato.BOOLEANO) error(msg);
    }

    private TipoDato promover(TipoDato i, TipoDato d) {
        return (i == TipoDato.DECIMAL || d == TipoDato.DECIMAL) ? TipoDato.DECIMAL : TipoDato.ENTERO;
    }

    private boolean compatible(TipoDato dest, TipoDato orig) {
        return dest == orig || (dest == TipoDato.DECIMAL && orig == TipoDato.ENTERO);
    }

    private void error(String msg) { throw new CompilerException("Semantico", 0, 0, msg); }

    // Exportar para SymbolTablePrinter
    public java.util.Set<String> obtenerVariables()     { return simbolos.keySet(); }
    public String obtenerTipo(String v)                 { Simbolo s = simbolos.get(v); return s!=null?s.tipo.toString():null; }
    public boolean esConstante(String v)                { Simbolo s = simbolos.get(v); return s!=null&&s.constante; }

    private static final class Simbolo {
        final TipoDato tipo; final boolean constante;
        Simbolo(TipoDato tipo, boolean constante) { this.tipo=tipo; this.constante=constante; }
    }
}