package compilador;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

enum OpCodigo {
    PUSH, LOAD, STORE, ADD, SUB, MUL, DIV, CMP_LT, CMP_LE, CMP_GT, CMP_GE, CMP_EQ, CMP_NE, AND, OR, NOT,
    JMP, JZ, JNZ, PRINT, LABEL, HALT
}

final class InstruccionObjeto {
    final OpCodigo op;
    final String argumento;

    InstruccionObjeto(OpCodigo op, String argumento) {
        this.op = op;
        this.argumento = argumento;
    }

    @Override
    public String toString() {
        return argumento == null ? op.name() : op.name() + " " + argumento;
    }
}

final class GeneradorCodigoObjeto {
    List<InstruccionObjeto> generar(List<IRInstruction> ir) {
        List<InstruccionObjeto> objeto = new ArrayList<>();
        for (IRInstruction i : ir) {
            switch (i.op) {
                case "DECL" -> objeto.add(new InstruccionObjeto(OpCodigo.LABEL, "decl:" + i.resultado + ":" + i.arg1 + ":" + i.arg2));
                case "MOV" -> {
                    objeto.add(new InstruccionObjeto(esLiteral(i.arg1) ? OpCodigo.PUSH : OpCodigo.LOAD, i.arg1));
                    objeto.add(new InstruccionObjeto(OpCodigo.STORE, i.resultado));
                }
                case "PRINT" -> objeto.add(new InstruccionObjeto(OpCodigo.PRINT, i.arg1));
                case "JMP" -> objeto.add(new InstruccionObjeto(OpCodigo.JMP, i.resultado));
                case "JZ" -> {
                    objeto.add(new InstruccionObjeto(esLiteral(i.arg1) ? OpCodigo.PUSH : OpCodigo.LOAD, i.arg1));
                    objeto.add(new InstruccionObjeto(OpCodigo.JZ, i.resultado));
                }
                case "JNZ" -> {
                    objeto.add(new InstruccionObjeto(esLiteral(i.arg1) ? OpCodigo.PUSH : OpCodigo.LOAD, i.arg1));
                    objeto.add(new InstruccionObjeto(OpCodigo.JNZ, i.resultado));
                }
                case "LABEL" -> objeto.add(new InstruccionObjeto(OpCodigo.LABEL, i.resultado));
                case "+" -> objeto.addAll(binaria(i, OpCodigo.ADD));
                case "-" -> objeto.addAll(binaria(i, OpCodigo.SUB));
                case "*" -> objeto.addAll(binaria(i, OpCodigo.MUL));
                case "/" -> objeto.addAll(binaria(i, OpCodigo.DIV));
                case "<" -> objeto.addAll(binaria(i, OpCodigo.CMP_LT));
                case "<=" -> objeto.addAll(binaria(i, OpCodigo.CMP_LE));
                case ">" -> objeto.addAll(binaria(i, OpCodigo.CMP_GT));
                case ">=" -> objeto.addAll(binaria(i, OpCodigo.CMP_GE));
                case "==" -> objeto.addAll(binaria(i, OpCodigo.CMP_EQ));
                case "!=" -> objeto.addAll(binaria(i, OpCodigo.CMP_NE));
                case "&&" -> objeto.addAll(binaria(i, OpCodigo.AND));
                case "||" -> objeto.addAll(binaria(i, OpCodigo.OR));
                case "UNARY_!" -> {
                    objeto.add(new InstruccionObjeto(esLiteral(i.arg1) ? OpCodigo.PUSH : OpCodigo.LOAD, i.arg1));
                    objeto.add(new InstruccionObjeto(OpCodigo.NOT, null));
                    objeto.add(new InstruccionObjeto(OpCodigo.STORE, i.resultado));
                }
                case "UNARY_-" -> {
                    objeto.add(new InstruccionObjeto(esLiteral(i.arg1) ? OpCodigo.PUSH : OpCodigo.LOAD, i.arg1));
                    objeto.add(new InstruccionObjeto(OpCodigo.PUSH, "-1"));
                    objeto.add(new InstruccionObjeto(OpCodigo.MUL, null));
                    objeto.add(new InstruccionObjeto(OpCodigo.STORE, i.resultado));
                }
                default -> throw new CompilerException("Objeto", 0, 0, "IR no soportado: " + i.op);
            }
        }
        objeto.add(new InstruccionObjeto(OpCodigo.HALT, null));
        return objeto;
    }

    private List<InstruccionObjeto> binaria(IRInstruction i, OpCodigo op) {
        List<InstruccionObjeto> out = new ArrayList<>();
        out.add(new InstruccionObjeto(esLiteral(i.arg1) ? OpCodigo.PUSH : OpCodigo.LOAD, i.arg1));
        out.add(new InstruccionObjeto(esLiteral(i.arg2) ? OpCodigo.PUSH : OpCodigo.LOAD, i.arg2));
        out.add(new InstruccionObjeto(op, null));
        out.add(new InstruccionObjeto(OpCodigo.STORE, i.resultado));
        return out;
    }

    private boolean esLiteral(String valor) {
        return valor != null && (valor.matches("-?\\d+(\\.\\d+)?") || (valor.startsWith("\"") && valor.endsWith("\"")));
    }
}

final class MaquinaVirtual {
    private final Map<String, Object> memoria = new HashMap<>();
    private final Map<String, Integer> etiquetas = new HashMap<>();
    private final List<InstruccionObjeto> programa;
    private final List<Object> pila = new ArrayList<>();

    MaquinaVirtual(List<InstruccionObjeto> programa) {
        this.programa = programa;
        for (int i = 0; i < programa.size(); i++) {
            InstruccionObjeto instr = programa.get(i);
            if (instr.op == OpCodigo.LABEL && instr.argumento != null) {
                etiquetas.put(instr.argumento, i);
            }
        }
    }

    void ejecutar() {
        for (int ip = 0; ip < programa.size(); ip++) {
            InstruccionObjeto in = programa.get(ip);
            switch (in.op) {
                case PUSH -> pila.add(parsearLiteral(in.argumento));
                case LOAD -> pila.add(memoria.getOrDefault(in.argumento, 0));
                case STORE -> memoria.put(in.argumento, desapilar());
                case ADD -> pila.add(numerico(desapilar()) + numerico(desapilar()));
                case SUB -> { double b = numerico(desapilar()); double a = numerico(desapilar()); pila.add(a - b); }
                case MUL -> pila.add(numerico(desapilar()) * numerico(desapilar()));
                case DIV -> { double b = numerico(desapilar()); double a = numerico(desapilar()); pila.add(a / b); }
                case CMP_LT -> comparar((a, b) -> a < b);
                case CMP_LE -> comparar((a, b) -> a <= b);
                case CMP_GT -> comparar((a, b) -> a > b);
                case CMP_GE -> comparar((a, b) -> a >= b);
                case CMP_EQ -> comparar((a, b) -> a.doubleValue() == b.doubleValue());
                case CMP_NE -> comparar((a, b) -> a.doubleValue() != b.doubleValue());
                case AND -> pila.add((verdadero(desapilar()) && verdadero(desapilar())) ? 1 : 0);
                case OR -> pila.add((verdadero(desapilar()) || verdadero(desapilar())) ? 1 : 0);
                case NOT -> pila.add(verdadero(desapilar()) ? 0 : 1);
                case JMP -> ip = etiquetas.getOrDefault(in.argumento, ip) - 1;
                case JZ -> { if (!verdadero(desapilar())) ip = etiquetas.getOrDefault(in.argumento, ip) - 1; }
                case JNZ -> { if (verdadero(desapilar())) ip = etiquetas.getOrDefault(in.argumento, ip) - 1; }
                case PRINT -> System.out.println(formatear(valorDe(in.argumento)));
                case LABEL -> { }
                case HALT -> { return; }
            }
        }
    }

    private void comparar(Comparador c) {
        double b = numerico(desapilar());
        double a = numerico(desapilar());
        pila.add(c.evaluar(a, b) ? 1 : 0);
    }

    private Object valorDe(String arg) {
        if (arg == null) return 0;
        if (arg.startsWith("\"") && arg.endsWith("\"")) return arg.substring(1, arg.length() - 1);
        if (arg.matches("-?\\d+")) return Integer.parseInt(arg);
        if (arg.matches("-?\\d+\\.\\d+")) return Double.parseDouble(arg);
        return memoria.getOrDefault(arg, 0);
    }

    private Object parsearLiteral(String lit) {
        return valorDe(lit);
    }

    private Object desapilar() {
        return pila.remove(pila.size() - 1);
    }

    private double numerico(Object valor) {
        if (valor instanceof Integer e) return e.doubleValue();
        if (valor instanceof Double d) return d;
        return Double.parseDouble(String.valueOf(valor));
    }

    private boolean verdadero(Object valor) {
        if (valor instanceof Integer e) return e != 0;
        if (valor instanceof Double d) return d != 0.0;
        if (valor instanceof String t) return !t.isEmpty();
        return valor != null;
    }

    private String formatear(Object valor) {
        if (valor instanceof Double d && Math.floor(d) == d) return String.valueOf(d.intValue());
        return String.valueOf(valor);
    }

    private interface Comparador { boolean evaluar(Double a, Double b); }
}


