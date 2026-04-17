package compilador;

import java.util.ArrayList;
import java.util.List;

// ── Instrucción IR ────────────────────────────────────────────────────────────
final class IRInstruction {
    final String op;
    final String arg1;
    final String arg2;
    final String resultado;

    IRInstruction(String op, String arg1, String arg2, String resultado) {
        this.op = op; this.arg1 = arg1; this.arg2 = arg2; this.resultado = resultado;
    }

    @Override
    public String toString() {
        if ("LABEL".equals(op)) return resultado + ":";
        return switch (op) {
            case "DECL"    -> "DECL " + ns(resultado) + " : " + ns(arg1) + " " + ns(arg2);
            case "MOV"     -> ns(resultado) + " = " + ns(arg1);
            case "PRINT"   -> "PRINT " + ns(arg1);
            case "READ"    -> ns(resultado) + " = leer(" + (arg1 != null ? arg1 : "") + ")";  // NUEVO
            case "JMP"     -> "GOTO " + ns(resultado);
            case "JZ"      -> "IF_FALSE " + ns(arg1) + " GOTO " + ns(resultado);
            case "JNZ"     -> "IF " + ns(arg1) + " GOTO " + ns(resultado);
            case "+", "-", "*", "/", "%",
                 "<", "<=", ">", ">=", "==", "!=", "&&", "||" ->
                    ns(resultado) + " = " + ns(arg1) + " " + op + " " + ns(arg2);
            case "UNARY_-" -> ns(resultado) + " = -" + ns(arg1);
            case "UNARY_!" -> ns(resultado) + " = !" + ns(arg1);
            default        -> op + " " + ns(arg1) + " " + ns(arg2) + " " + ns(resultado);
        };
    }

    private String ns(String v) { return v == null ? "_" : v; }
}

// ── Programa IR ───────────────────────────────────────────────────────────────
final class IRPrograma {
    final List<IRInstruction> instrucciones = new ArrayList<>();
}

// ── Generador de IR ───────────────────────────────────────────────────────────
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
        for (Sentencia s : bloque.sentencias) emitirSentencia(s);
    }

    private void emitirSentencia(Sentencia sentencia) {
        if (sentencia instanceof Bloque b)          { emitirBloque(b); return; }

        if (sentencia instanceof Declaracion d) {
            ir.instrucciones.add(new IRInstruction("DECL",
                    d.tipo.name(), d.constante ? "CONST" : "VAR", d.nombre));
            if (d.inicializador != null) {
                String val = emitirExpresion(d.inicializador);
                ir.instrucciones.add(new IRInstruction("MOV", val, null, d.nombre));
            }
            return;
        }

        if (sentencia instanceof Asignacion a) {
            String val = emitirExpresion(a.expresion);
            ir.instrucciones.add(new IRInstruction("MOV", val, null, a.nombre));
            return;
        }

        if (sentencia instanceof Imprimir i) {
            String val = emitirExpresion(i.expresion);
            ir.instrucciones.add(new IRInstruction("PRINT", val, null, null));
            return;
        }

        if (sentencia instanceof Si si) {
            String lblSino = nuevaEtiqueta(), lblFin = nuevaEtiqueta();
            String cond = emitirExpresion(si.condicion);
            ir.instrucciones.add(new IRInstruction("JZ", cond, null, lblSino));
            emitirSentencia(si.entonces);
            ir.instrucciones.add(new IRInstruction("JMP", null, null, lblFin));
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, lblSino));
            if (si.sino != null) emitirSentencia(si.sino);
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, lblFin));
            return;
        }

        if (sentencia instanceof Mientras m) {
            String lblIni = nuevaEtiqueta(), lblFin = nuevaEtiqueta();
            pilasBreak.add(lblFin);
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, lblIni));
            String cond = emitirExpresion(m.condicion);
            ir.instrucciones.add(new IRInstruction("JZ", cond, null, lblFin));
            emitirSentencia(m.cuerpo);
            ir.instrucciones.add(new IRInstruction("JMP", null, null, lblIni));
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, lblFin));
            pilasBreak.remove(pilasBreak.size() - 1);
            return;
        }

        if (sentencia instanceof HacerMientras hm) {
            String lblIni = nuevaEtiqueta(), lblFin = nuevaEtiqueta();
            pilasBreak.add(lblFin);
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, lblIni));
            emitirSentencia(hm.cuerpo);
            String cond = emitirExpresion(hm.condicion);
            ir.instrucciones.add(new IRInstruction("JNZ", cond, null, lblIni));
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, lblFin));
            pilasBreak.remove(pilasBreak.size() - 1);
            return;
        }

        if (sentencia instanceof Para p) {
            String lblIni = nuevaEtiqueta(), lblFin = nuevaEtiqueta();
            pilasBreak.add(lblFin);
            if (p.inicializacion != null) emitirSentencia(p.inicializacion);
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, lblIni));
            if (p.condicion != null) {
                String cond = emitirExpresion(p.condicion);
                ir.instrucciones.add(new IRInstruction("JZ", cond, null, lblFin));
            }
            emitirSentencia(p.cuerpo);
            if (p.actualizacion != null) emitirSentencia(p.actualizacion);
            ir.instrucciones.add(new IRInstruction("JMP", null, null, lblIni));
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, lblFin));
            pilasBreak.remove(pilasBreak.size() - 1);
            return;
        }

        if (sentencia instanceof Segun seg) {
            String ctrlVal = emitirExpresion(seg.expresion);
            String lblFin = nuevaEtiqueta();
            pilasBreak.add(lblFin);
            String lblDef = seg.defecto == null ? lblFin : nuevaEtiqueta();
            List<String> lblCasos = new ArrayList<>();
            for (Caso ignored : seg.casos) lblCasos.add(nuevaEtiqueta());

            for (int i = 0; i < seg.casos.size(); i++) {
                String t = nuevoTemporal();
                ir.instrucciones.add(new IRInstruction("==", ctrlVal, litStr(seg.casos.get(i).valor), t));
                ir.instrucciones.add(new IRInstruction("JNZ", t, null, lblCasos.get(i)));
            }
            ir.instrucciones.add(new IRInstruction("JMP", null, null, lblDef));
            for (int i = 0; i < seg.casos.size(); i++) {
                ir.instrucciones.add(new IRInstruction("LABEL", null, null, lblCasos.get(i)));
                for (Sentencia interna : seg.casos.get(i).sentencias) {
                    if (interna instanceof Romper)
                        ir.instrucciones.add(new IRInstruction("JMP", null, null, lblFin));
                    else emitirSentencia(interna);
                }
            }
            if (seg.defecto != null) {
                ir.instrucciones.add(new IRInstruction("LABEL", null, null, lblDef));
                emitirBloque(seg.defecto);
            }
            ir.instrucciones.add(new IRInstruction("LABEL", null, null, lblFin));
            pilasBreak.remove(pilasBreak.size() - 1);
            return;
        }

        if (sentencia instanceof Romper) {
            if (pilasBreak.isEmpty())
                throw new CompilerException("IR", 0, 0, "'romper' fuera de ciclo o segun");
            ir.instrucciones.add(new IRInstruction("JMP", null, null,
                    pilasBreak.get(pilasBreak.size() - 1)));
        }
    }

    private String emitirExpresion(Expresion expresion) {
        if (expresion instanceof Literal l)  return litStr(l);
        if (expresion instanceof Variable v) return v.nombre;

        // NUEVO: leer desde teclado
        if (expresion instanceof LeerExpr lr) {
            String t = nuevoTemporal();
            ir.instrucciones.add(new IRInstruction("READ",
                    lr.prompt != null ? '"' + lr.prompt + '"' : null, null, t));
            return t;
        }

        if (expresion instanceof Unary u) {
            String op = emitirExpresion(u.expresion);
            String t  = nuevoTemporal();
            ir.instrucciones.add(new IRInstruction("UNARY_" + u.operador, op, null, t));
            return t;
        }

        if (expresion instanceof Binaria b) {
            String izq = emitirExpresion(b.izquierda);
            String der = emitirExpresion(b.derecha);
            String t   = nuevoTemporal();
            ir.instrucciones.add(new IRInstruction(b.operador, izq, der, t));
            return t;
        }

        throw new CompilerException("IR", 0, 0, "Expresion no soportada");
    }

    private String litStr(Literal l) {
        return l.tipo == TipoDato.TEXTO
                ? '"' + l.valor.toString().replace("\"", "\\\"") + '"'
                : String.valueOf(l.valor);
    }

    private String nuevoTemporal() { return "T" + ++temporales; }
    private String nuevaEtiqueta() { return "L" + ++etiquetas;  }
}