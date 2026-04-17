package compilador;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Optimizer {

    List<IRInstruction> optimizar(List<IRInstruction> entrada) {
        List<IRInstruction> resultado = new ArrayList<>();
        Map<String, String> copias = new HashMap<>();

        for (IRInstruction ins : entrada) {

            // Copy propagation
            if ("MOV".equals(ins.op) && ins.arg1 != null && ins.resultado != null) {
                String origen = resolver(ins.arg1, copias);
                copias.put(ins.resultado, origen);
                resultado.add(new IRInstruction("MOV", origen, null, ins.resultado));
                continue;
            }

            // Constant folding + algebraic simplification
            if (esAritmetica(ins.op) && ins.arg1 != null && ins.arg2 != null) {
                String a1 = resolver(ins.arg1, copias);
                String a2 = resolver(ins.arg2, copias);
                IRInstruction plegada = plegar(ins.op, a1, a2, ins.resultado);
                if (plegada != null) { resultado.add(plegada); continue; }
                IRInstruction simplif  = simplificar(ins.op, a1, a2, ins.resultado);
                if (simplif  != null) { resultado.add(simplif);  continue; }
                resultado.add(new IRInstruction(ins.op, a1, a2, ins.resultado));
                continue;
            }

            resultado.add(ins);

            // Invalidar propagación en saltos y etiquetas
            if ("LABEL".equals(ins.op) || "JMP".equals(ins.op)
                    || "JZ".equals(ins.op) || "JNZ".equals(ins.op)) {
                copias.clear();
            }
        }
        return resultado;
    }

    private String resolver(String v, Map<String, String> copias) {
        String cur = v;
        while (copias.containsKey(cur) && !copias.get(cur).equals(cur)) cur = copias.get(cur);
        return cur;
    }

    private boolean esNum(String v) { return v != null && v.matches("-?\\d+(\\.\\d+)?"); }

    private boolean esAritmetica(String op) {
        return switch (op) {
            case "+", "-", "*", "/", "%",
                 "<", "<=", ">", ">=", "==", "!=" -> true;
            default -> false;
        };
    }

    private IRInstruction plegar(String op, String a1, String a2, String r) {
        if (!esNum(a1) || !esNum(a2)) return null;
        double a = Double.parseDouble(a1), b = Double.parseDouble(a2);
        return switch (op) {
            case "+"  -> movN(a + b, r);
            case "-"  -> movN(a - b, r);
            case "*"  -> movN(a * b, r);
            case "/"  -> movN(a / b, r);
            case "%"  -> movN(a % b, r);    // NUEVO
            case "<"  -> movB(a <  b, r);
            case "<=" -> movB(a <= b, r);
            case ">"  -> movB(a >  b, r);
            case ">=" -> movB(a >= b, r);
            case "==" -> movB(a == b, r);
            case "!=" -> movB(a != b, r);
            default   -> null;
        };
    }

    private IRInstruction simplificar(String op, String a1, String a2, String r) {
        if ("+".equals(op)) {
            if ("0".equals(a1)) return new IRInstruction("MOV", a2, null, r);
            if ("0".equals(a2)) return new IRInstruction("MOV", a1, null, r);
        }
        if ("-".equals(op) && "0".equals(a2)) return new IRInstruction("MOV", a1, null, r);
        if ("*".equals(op)) {
            if ("1".equals(a1)) return new IRInstruction("MOV", a2, null, r);
            if ("1".equals(a2)) return new IRInstruction("MOV", a1, null, r);
            if ("0".equals(a1) || "0".equals(a2)) return new IRInstruction("MOV", "0", null, r);
        }
        if ("/".equals(op) && "1".equals(a2)) return new IRInstruction("MOV", a1, null, r);
        return null;
    }

    private IRInstruction movN(double v, String r) {
        return new IRInstruction("MOV",
                Math.floor(v)==v ? String.valueOf((long)v) : String.valueOf(v), null, r);
    }
    private IRInstruction movB(boolean v, String r) {
        return new IRInstruction("MOV", v ? "1" : "0", null, r);
    }
}