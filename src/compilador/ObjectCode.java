package compilador;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

// ── Opcodes ───────────────────────────────────────────────────────────────────
enum OpCodigo {
    PUSH, LOAD, STORE,
    ADD, SUB, MUL, DIV, MOD,          // MOD es nuevo
    CMP_LT, CMP_LE, CMP_GT, CMP_GE, CMP_EQ, CMP_NE,
    AND, OR, NOT,
    JMP, JZ, JNZ,
    PRINT, READ,                       // READ es nuevo
    LABEL, HALT
}

// ── Instrucción objeto ────────────────────────────────────────────────────────
final class InstruccionObjeto {
    final OpCodigo op;
    final String argumento;

    InstruccionObjeto(OpCodigo op, String argumento) { this.op = op; this.argumento = argumento; }

    @Override
    public String toString() {
        return argumento == null ? op.name() : op.name() + " " + argumento;
    }
}

// ── Generador de código objeto ────────────────────────────────────────────────
final class GeneradorCodigoObjeto {

    List<InstruccionObjeto> generar(List<IRInstruction> ir) {
        List<InstruccionObjeto> obj = new ArrayList<>();

        for (IRInstruction i : ir) {
            switch (i.op) {
                case "DECL"  -> obj.add(new InstruccionObjeto(OpCodigo.LABEL,
                                    "decl:" + i.resultado + ":" + i.arg1 + ":" + i.arg2));
                case "MOV"   -> {
                    obj.add(new InstruccionObjeto(esLit(i.arg1) ? OpCodigo.PUSH : OpCodigo.LOAD, i.arg1));
                    obj.add(new InstruccionObjeto(OpCodigo.STORE, i.resultado));
                }
                case "PRINT" -> obj.add(new InstruccionObjeto(OpCodigo.PRINT, i.arg1));
                // NUEVO: READ genera instrucción READ con prompt opcional
                case "READ"  -> {
                    obj.add(new InstruccionObjeto(OpCodigo.READ,  i.arg1));   // arg1 = prompt o null
                    obj.add(new InstruccionObjeto(OpCodigo.STORE, i.resultado));
                }
                case "JMP"   -> obj.add(new InstruccionObjeto(OpCodigo.JMP, i.resultado));
                case "JZ"    -> {
                    obj.add(new InstruccionObjeto(esLit(i.arg1) ? OpCodigo.PUSH : OpCodigo.LOAD, i.arg1));
                    obj.add(new InstruccionObjeto(OpCodigo.JZ, i.resultado));
                }
                case "JNZ"   -> {
                    obj.add(new InstruccionObjeto(esLit(i.arg1) ? OpCodigo.PUSH : OpCodigo.LOAD, i.arg1));
                    obj.add(new InstruccionObjeto(OpCodigo.JNZ, i.resultado));
                }
                case "LABEL" -> obj.add(new InstruccionObjeto(OpCodigo.LABEL, i.resultado));
                case "+"     -> obj.addAll(binaria(i, OpCodigo.ADD));
                case "-"     -> obj.addAll(binaria(i, OpCodigo.SUB));
                case "*"     -> obj.addAll(binaria(i, OpCodigo.MUL));
                case "/"     -> obj.addAll(binaria(i, OpCodigo.DIV));
                case "%"     -> obj.addAll(binaria(i, OpCodigo.MOD));   // NUEVO
                case "<"     -> obj.addAll(binaria(i, OpCodigo.CMP_LT));
                case "<="    -> obj.addAll(binaria(i, OpCodigo.CMP_LE));
                case ">"     -> obj.addAll(binaria(i, OpCodigo.CMP_GT));
                case ">="    -> obj.addAll(binaria(i, OpCodigo.CMP_GE));
                case "=="    -> obj.addAll(binaria(i, OpCodigo.CMP_EQ));
                case "!="    -> obj.addAll(binaria(i, OpCodigo.CMP_NE));
                case "&&"    -> obj.addAll(binaria(i, OpCodigo.AND));
                case "||"    -> obj.addAll(binaria(i, OpCodigo.OR));
                case "UNARY_!" -> {
                    obj.add(new InstruccionObjeto(esLit(i.arg1) ? OpCodigo.PUSH : OpCodigo.LOAD, i.arg1));
                    obj.add(new InstruccionObjeto(OpCodigo.NOT, null));
                    obj.add(new InstruccionObjeto(OpCodigo.STORE, i.resultado));
                }
                case "UNARY_-" -> {
                    obj.add(new InstruccionObjeto(esLit(i.arg1) ? OpCodigo.PUSH : OpCodigo.LOAD, i.arg1));
                    obj.add(new InstruccionObjeto(OpCodigo.PUSH, "-1"));
                    obj.add(new InstruccionObjeto(OpCodigo.MUL, null));
                    obj.add(new InstruccionObjeto(OpCodigo.STORE, i.resultado));
                }
                default -> throw new CompilerException("Objeto", 0, 0, "IR no soportado: " + i.op);
            }
        }
        obj.add(new InstruccionObjeto(OpCodigo.HALT, null));
        return obj;
    }

    private List<InstruccionObjeto> binaria(IRInstruction i, OpCodigo op) {
        List<InstruccionObjeto> out = new ArrayList<>();
        out.add(new InstruccionObjeto(esLit(i.arg1) ? OpCodigo.PUSH : OpCodigo.LOAD, i.arg1));
        out.add(new InstruccionObjeto(esLit(i.arg2) ? OpCodigo.PUSH : OpCodigo.LOAD, i.arg2));
        out.add(new InstruccionObjeto(op, null));
        out.add(new InstruccionObjeto(OpCodigo.STORE, i.resultado));
        return out;
    }

    private boolean esLit(String v) {
        return v != null && (v.matches("-?\\d+(\\.\\d+)?") || (v.startsWith("\"") && v.endsWith("\"")));
    }
}

// ── Máquina virtual ───────────────────────────────────────────────────────────
final class MaquinaVirtual {
    private final Map<String, Object> memoria  = new HashMap<>();
    private final Map<String, Integer> etiquetas = new HashMap<>();
    private final List<InstruccionObjeto> programa;
    private final List<Object> pila = new ArrayList<>();
    private final Scanner scanner = new Scanner(System.in);   // NUEVO: para leer del teclado

    MaquinaVirtual(List<InstruccionObjeto> programa) {
        this.programa = programa;
        for (int i = 0; i < programa.size(); i++) {
            InstruccionObjeto ins = programa.get(i);
            if (ins.op == OpCodigo.LABEL && ins.argumento != null)
                etiquetas.put(ins.argumento, i);
        }
    }

    void ejecutar() {
        for (int ip = 0; ip < programa.size(); ip++) {
            InstruccionObjeto in = programa.get(ip);
            switch (in.op) {
                case PUSH  -> pila.add(parseLit(in.argumento));
                case LOAD  -> pila.add(memoria.getOrDefault(in.argumento, 0));
                case STORE -> memoria.put(in.argumento, pop());
                case ADD   -> pila.add(num(pop()) + num(pop()));
                case SUB   -> { double b=num(pop()); double a=num(pop()); pila.add(a-b); }
                case MUL   -> pila.add(num(pop()) * num(pop()));
                case DIV   -> { double b=num(pop()); double a=num(pop()); pila.add(a/b); }
                // NUEVO: módulo
                case MOD   -> { double b=num(pop()); double a=num(pop()); pila.add(a % b); }
                case CMP_LT-> cmp((a,b)->a<b);
                case CMP_LE-> cmp((a,b)->a<=b);
                case CMP_GT-> cmp((a,b)->a>b);
                case CMP_GE-> cmp((a,b)->a>=b);
                case CMP_EQ-> cmp((a,b)->a.doubleValue()==b.doubleValue());
                case CMP_NE-> cmp((a,b)->a.doubleValue()!=b.doubleValue());
                case AND   -> pila.add((bool(pop())&&bool(pop()))?1:0);
                case OR    -> pila.add((bool(pop())||bool(pop()))?1:0);
                case NOT   -> pila.add(bool(pop())?0:1);
                case JMP   -> ip = etiquetas.getOrDefault(in.argumento, ip) - 1;
                case JZ    -> { if (!bool(pop())) ip = etiquetas.getOrDefault(in.argumento, ip)-1; }
                case JNZ   -> { if  (bool(pop())) ip = etiquetas.getOrDefault(in.argumento, ip)-1; }
                case PRINT -> System.out.println(fmt(valueOf(in.argumento)));
                // NUEVO: READ lee del teclado
                case READ  -> {
                    String prompt = in.argumento;
                    if (prompt != null) {
                        // quitar comillas si las tiene
                        if (prompt.startsWith("\"") && prompt.endsWith("\""))
                            prompt = prompt.substring(1, prompt.length()-1);
                        System.out.print(prompt);
                    }
                    String linea = scanner.nextLine().trim();
                    // intentar parsear como número, si no, dejar como texto
                    try   { pila.add(Integer.parseInt(linea)); }
                    catch (NumberFormatException e1) {
                        try { pila.add(Double.parseDouble(linea)); }
                        catch (NumberFormatException e2) { pila.add(linea); }
                    }
                }
                case LABEL -> { /* no-op */ }
                case HALT  -> { return; }
            }
        }
    }

    private void cmp(Cmp c) {
        double b = num(pop()); double a = num(pop());
        pila.add(c.eval(a, b) ? 1 : 0);
    }

    private Object valueOf(String arg) {
        if (arg == null) return 0;
        if (arg.startsWith("\"") && arg.endsWith("\"")) return arg.substring(1, arg.length()-1);
        if (arg.matches("-?\\d+"))       return Integer.parseInt(arg);
        if (arg.matches("-?\\d+\\.\\d+"))return Double.parseDouble(arg);
        return memoria.getOrDefault(arg, 0);
    }

    private Object parseLit(String lit) { return valueOf(lit); }
    private Object pop()               { return pila.remove(pila.size()-1); }

    private double num(Object v) {
        if (v instanceof Integer i) return i.doubleValue();
        if (v instanceof Double  d) return d;
        return Double.parseDouble(String.valueOf(v));
    }

    private boolean bool(Object v) {
        if (v instanceof Integer i) return i != 0;
        if (v instanceof Double  d) return d != 0.0;
        if (v instanceof String  s) return !s.isEmpty();
        return v != null;
    }

    private String fmt(Object v) {
        if (v instanceof Double d && Math.floor(d)==d) return String.valueOf(d.intValue());
        return String.valueOf(v);
    }

    private interface Cmp { boolean eval(Double a, Double b); }
}