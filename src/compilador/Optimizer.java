package compilador;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Optimizer {
    List<IRInstruction> optimizar(List<IRInstruction> entrada) {
        List<IRInstruction> resultado = new ArrayList<>();
        Map<String, String> copias = new HashMap<>();
        for (IRInstruction instruccion : entrada) {
            if ("MOV".equals(instruccion.op) && instruccion.arg1 != null && instruccion.resultado != null) {
                String origen = resolverCopias(instruccion.arg1, copias);
                copias.put(instruccion.resultado, origen);
                resultado.add(new IRInstruction("MOV", origen, null, instruccion.resultado));
                continue;
            }
            if (esAritmetica(instruccion.op) && instruccion.arg1 != null && instruccion.arg2 != null) {
                String arg1 = resolverCopias(instruccion.arg1, copias);
                String arg2 = resolverCopias(instruccion.arg2, copias);
                IRInstruction plegada = plegarConstantes(instruccion.op, arg1, arg2, instruccion.resultado);
                if (plegada != null) {
                    resultado.add(plegada);
                    continue;
                }
                IRInstruction simplificada = simplificarAlgebraica(instruccion.op, arg1, arg2, instruccion.resultado);
                if (simplificada != null) {
                    resultado.add(simplificada);
                    continue;
                }
                resultado.add(new IRInstruction(instruccion.op, arg1, arg2, instruccion.resultado));
                continue;
            }
            resultado.add(instruccion);
            if (instruccion.op.equals("LABEL") || instruccion.op.equals("JMP") || instruccion.op.equals("JZ") || instruccion.op.equals("JNZ")) {
                copias.clear();
            }
        }
        return resultado;
    }

    private String resolverCopias(String valor, Map<String, String> copias) {
        String actual = valor;
        while (copias.containsKey(actual) && !copias.get(actual).equals(actual)) {
            actual = copias.get(actual);
        }
        return actual;
    }

    private boolean esNumero(String valor) {
        return valor != null && valor.matches("-?\\d+(\\.\\d+)?");
    }

    private boolean esAritmetica(String op) {
        return "+".equals(op) || "-".equals(op) || "*".equals(op) || "/".equals(op)
                || "<".equals(op) || "<=".equals(op) || ">".equals(op) || ">=".equals(op)
                || "==".equals(op) || "!=".equals(op);
    }

    private IRInstruction plegarConstantes(String op, String a1, String a2, String r) {
        if (!esNumero(a1) || !esNumero(a2)) {
            return null;
        }
        double a = Double.parseDouble(a1);
        double b = Double.parseDouble(a2);
        return switch (op) {
            case "+" -> movNumero(a + b, r);
            case "-" -> movNumero(a - b, r);
            case "*" -> movNumero(a * b, r);
            case "/" -> movNumero(a / b, r);
            case "<" -> movBooleano(a < b, r);
            case "<=" -> movBooleano(a <= b, r);
            case ">" -> movBooleano(a > b, r);
            case ">=" -> movBooleano(a >= b, r);
            case "==" -> movBooleano(a == b, r);
            case "!=" -> movBooleano(a != b, r);
            default -> null;
        };
    }

    private IRInstruction simplificarAlgebraica(String op, String a1, String a2, String r) {
        if ("+".equals(op)) {
            if ("0".equals(a1)) return new IRInstruction("MOV", a2, null, r);
            if ("0".equals(a2)) return new IRInstruction("MOV", a1, null, r);
        }
        if ("-".equals(op) && "0".equals(a2)) {
            return new IRInstruction("MOV", a1, null, r);
        }
        if ("*".equals(op)) {
            if ("1".equals(a1)) return new IRInstruction("MOV", a2, null, r);
            if ("1".equals(a2)) return new IRInstruction("MOV", a1, null, r);
            if ("0".equals(a1) || "0".equals(a2)) return new IRInstruction("MOV", "0", null, r);
        }
        if ("/".equals(op) && "1".equals(a2)) {
            return new IRInstruction("MOV", a1, null, r);
        }
        return null;
    }

    private IRInstruction movNumero(double valor, String resultado) {
        if (Math.floor(valor) == valor) {
            return new IRInstruction("MOV", String.valueOf((long) valor), null, resultado);
        }
        return new IRInstruction("MOV", String.valueOf(valor), null, resultado);
    }

    private IRInstruction movBooleano(boolean valor, String resultado) {
        return new IRInstruction("MOV", valor ? "1" : "0", null, resultado);
    }
}


