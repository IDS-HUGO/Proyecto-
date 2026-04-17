package compilador;

import java.util.*;

final class AstPrinter {
    String imprimir(Programa programa) {
        StringBuilder sb = new StringBuilder();
        sb.append("Programa(").append(programa.nombre).append(")").append(System.lineSeparator());
        if (programa.bloque != null) {
            imprimirSentencia(programa.bloque, sb, 0);
        }
        return sb.toString();
    }

    String imprimirConRamas(Programa programa) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n");
        
        NodoArbol raiz = convertirAArbol("Programa", programa.bloque);
        imprimirArbolRecursivo(raiz, sb, "", true);
        
        return sb.toString();
    }

    private void imprimirArbolRecursivo(NodoArbol nodo, StringBuilder sb, String prefijo, boolean esUltimo) {
        if (nodo == null) return;
        
        sb.append(prefijo);
        sb.append(esUltimo ? "└── " : "├── ");
        sb.append(nodo.valor).append("\n");
        
        if (nodo.izquierda != null || nodo.derecha != null) {
            if (nodo.izquierda != null) {
                imprimirArbolRecursivo(nodo.izquierda, sb, 
                    prefijo + (esUltimo ? "    " : "│   "), 
                    nodo.derecha == null);
            }
            if (nodo.derecha != null) {
                imprimirArbolRecursivo(nodo.derecha, sb, 
                    prefijo + (esUltimo ? "    " : "│   "), 
                    true);
            }
        }
    }

    private NodoArbol convertirAArbol(String nombre, Bloque bloque) {
        NodoArbol nodo = new NodoArbol("Prog");
        
        if (bloque != null && bloque.sentencias != null && !bloque.sentencias.isEmpty()) {
            List<NodoArbol> hijos = new ArrayList<>();
            for (Sentencia s : bloque.sentencias) {
                NodoArbol hijo = convertirSentenciaAArbol(s);
                if (hijo != null) hijos.add(hijo);
            }
            
            if (!hijos.isEmpty()) {
                nodo.izquierda = hijos.get(0);
                for (int i = 0; i < hijos.size() - 1; i++) {
                    hijos.get(i).derecha = hijos.get(i + 1);
                }
            }
        }
        
        return nodo;
    }

    private NodoArbol convertirSentenciaAArbol(Sentencia s) {
        if (s instanceof Bloque bloque) {
            NodoArbol nodo = new NodoArbol("Blq");
            if (bloque.sentencias != null && !bloque.sentencias.isEmpty()) {
                List<NodoArbol> hijos = new ArrayList<>();
                for (Sentencia sent : bloque.sentencias) {
                    NodoArbol hijo = convertirSentenciaAArbol(sent);
                    if (hijo != null) hijos.add(hijo);
                }
                if (!hijos.isEmpty()) {
                    nodo.izquierda = hijos.get(0);
                    for (int i = 0; i < hijos.size() - 1; i++) {
                        hijos.get(i).derecha = hijos.get(i + 1);
                    }
                }
            }
            return nodo;
        }
        if (s instanceof Declaracion d) {
            String tipo = d.tipo.toString().substring(0, 1);
            NodoArbol nodo = new NodoArbol("D(" + tipo + ")");
            if (d.inicializador != null) {
                nodo.izquierda = convertirExpresionAArbol(d.inicializador);
            }
            return nodo;
        }
        if (s instanceof Asignacion a) {
            NodoArbol nodo = new NodoArbol("=");
            nodo.izquierda = new NodoArbol("id");
            nodo.derecha = convertirExpresionAArbol(a.expresion);
            return nodo;
        }
        if (s instanceof Imprimir i) {
            NodoArbol nodo = new NodoArbol("Prt");
            nodo.izquierda = convertirExpresionAArbol(i.expresion);
            return nodo;
        }
        if (s instanceof Si si) {
            NodoArbol nodo = new NodoArbol("If");
            nodo.izquierda = convertirExpresionAArbol(si.condicion);
            NodoArbol entonces = new NodoArbol("T");
            entonces.izquierda = convertirSentenciaAArbol(si.entonces);
            if (si.sino != null) {
                NodoArbol sino = new NodoArbol("E");
                sino.izquierda = convertirSentenciaAArbol(si.sino);
                entonces.derecha = sino;
            }
            nodo.derecha = entonces;
            return nodo;
        }
        if (s instanceof Mientras m) {
            NodoArbol nodo = new NodoArbol("W");
            nodo.izquierda = convertirExpresionAArbol(m.condicion);
            nodo.derecha = convertirSentenciaAArbol(m.cuerpo);
            return nodo;
        }
        if (s instanceof HacerMientras hm) {
            NodoArbol nodo = new NodoArbol("Do");
            nodo.izquierda = convertirSentenciaAArbol(hm.cuerpo);
            nodo.derecha = convertirExpresionAArbol(hm.condicion);
            return nodo;
        }
        if (s instanceof Para p) {
            NodoArbol nodo = new NodoArbol("For");
            if (p.inicializacion != null) {
                nodo.izquierda = convertirSentenciaAArbol(p.inicializacion);
            }
            if (p.condicion != null) {
                NodoArbol cond = new NodoArbol("Cond");
                cond.izquierda = convertirExpresionAArbol(p.condicion);
                if (nodo.izquierda != null) {
                    nodo.izquierda.derecha = cond;
                } else {
                    nodo.izquierda = cond;
                }
            }
            if (p.actualizacion != null) {
                nodo.derecha = convertirSentenciaAArbol(p.actualizacion);
            }
            return nodo;
        }
        if (s instanceof Segun seg) {
            NodoArbol nodo = new NodoArbol("Swt");
            nodo.izquierda = convertirExpresionAArbol(seg.expresion);
            return nodo;
        }
        if (s instanceof Romper) {
            return new NodoArbol("Brk");
        }
        return null;
    }

    private NodoArbol convertirExpresionAArbol(Expresion e) {
        if (e instanceof Literal l) {
            Object val = l.valor;
            String str = val.toString();
            if (str.length() > 10) str = str.substring(0, 7) + "...";
            return new NodoArbol(str);
        }
        if (e instanceof Variable v) {
            return new NodoArbol("id");
        }
        if (e instanceof Unary u) {
            NodoArbol nodo = new NodoArbol(u.operador);
            nodo.izquierda = convertirExpresionAArbol(u.expresion);
            return nodo;
        }
        if (e instanceof Binaria b) {
            NodoArbol nodo = new NodoArbol(b.operador);
            nodo.izquierda = convertirExpresionAArbol(b.izquierda);
            nodo.derecha = convertirExpresionAArbol(b.derecha);
            return nodo;
        }
        return null;
    }

    private static class NodoArbol {
        String valor;
        NodoArbol izquierda;
        NodoArbol derecha;

        NodoArbol(String valor) {
            this.valor = valor;
        }
    }

    private void imprimirSentencia(Sentencia sentencia, StringBuilder sb, int nivel) {
        String prefijo = "  ".repeat(nivel);
        if (sentencia instanceof Bloque bloque) {
            sb.append(prefijo).append("Bloque").append(System.lineSeparator());
            for (Sentencia s : bloque.sentencias) {
                imprimirSentencia(s, sb, nivel + 1);
            }
            return;
        }
        if (sentencia instanceof Declaracion d) {
            sb.append(prefijo).append("Declaracion ").append(d.tipo).append(" ").append(d.nombre);
            if (d.constante) sb.append(" (const)");
            sb.append(System.lineSeparator());
            if (d.inicializador != null) imprimirExpresion(d.inicializador, sb, nivel + 1, "init");
            return;
        }
        if (sentencia instanceof Asignacion a) {
            sb.append(prefijo).append("Asignacion ").append(a.nombre).append(System.lineSeparator());
            imprimirExpresion(a.expresion, sb, nivel + 1, "valor");
            return;
        }
        if (sentencia instanceof Imprimir i) {
            sb.append(prefijo).append("Imprimir").append(System.lineSeparator());
            imprimirExpresion(i.expresion, sb, nivel + 1, "expr");
            return;
        }
        if (sentencia instanceof Si s) {
            sb.append(prefijo).append("Si").append(System.lineSeparator());
            imprimirExpresion(s.condicion, sb, nivel + 1, "condicion");
            sb.append(prefijo).append("  Entonces").append(System.lineSeparator());
            imprimirSentencia(s.entonces, sb, nivel + 2);
            if (s.sino != null) {
                sb.append(prefijo).append("  Sino").append(System.lineSeparator());
                imprimirSentencia(s.sino, sb, nivel + 2);
            }
            return;
        }
        if (sentencia instanceof Mientras m) {
            sb.append(prefijo).append("Mientras").append(System.lineSeparator());
            imprimirExpresion(m.condicion, sb, nivel + 1, "condicion");
            imprimirSentencia(m.cuerpo, sb, nivel + 1);
            return;
        }
        if (sentencia instanceof HacerMientras hm) {
            sb.append(prefijo).append("HacerMientras").append(System.lineSeparator());
            imprimirSentencia(hm.cuerpo, sb, nivel + 1);
            imprimirExpresion(hm.condicion, sb, nivel + 1, "condicion");
            return;
        }
        if (sentencia instanceof Para p) {
            sb.append(prefijo).append("Para").append(System.lineSeparator());
            if (p.inicializacion != null) {
                sb.append(prefijo).append("  init").append(System.lineSeparator());
                imprimirSentencia(p.inicializacion, sb, nivel + 2);
            }
            if (p.condicion != null) imprimirExpresion(p.condicion, sb, nivel + 1, "condicion");
            if (p.actualizacion != null) {
                sb.append(prefijo).append("  update").append(System.lineSeparator());
                imprimirSentencia(p.actualizacion, sb, nivel + 2);
            }
            imprimirSentencia(p.cuerpo, sb, nivel + 1);
            return;
        }
        if (sentencia instanceof Segun s) {
            sb.append(prefijo).append("Segun").append(System.lineSeparator());
            imprimirExpresion(s.expresion, sb, nivel + 1, "control");
            for (Caso c : s.casos) {
                sb.append(prefijo).append("  Caso ").append(c.valor.valor).append(System.lineSeparator());
                for (Sentencia interna : c.sentencias) imprimirSentencia(interna, sb, nivel + 2);
            }
            if (s.defecto != null) {
                sb.append(prefijo).append("  Defecto").append(System.lineSeparator());
                imprimirSentencia(s.defecto, sb, nivel + 2);
            }
            return;
        }
        if (sentencia instanceof Romper) sb.append(prefijo).append("Romper").append(System.lineSeparator());
    }

    private void imprimirExpresion(Expresion e, StringBuilder sb, int nivel, String etiqueta) {
        String prefijo = "  ".repeat(nivel);
        if (e instanceof Literal l) {
            sb.append(prefijo).append(etiqueta).append(": Literal(").append(l.valor).append(")").append(System.lineSeparator());
            return;
        }
        if (e instanceof Variable v) {
            sb.append(prefijo).append(etiqueta).append(": Variable(").append(v.nombre).append(")").append(System.lineSeparator());
            return;
        }
        if (e instanceof Unary u) {
            sb.append(prefijo).append(etiqueta).append(": Unary(").append(u.operador).append(")").append(System.lineSeparator());
            imprimirExpresion(u.expresion, sb, nivel + 1, "arg");
            return;
        }
        if (e instanceof Binaria b) {
            sb.append(prefijo).append(etiqueta).append(": Binaria(").append(b.operador).append(")").append(System.lineSeparator());
            imprimirExpresion(b.izquierda, sb, nivel + 1, "izq");
            imprimirExpresion(b.derecha, sb, nivel + 1, "der");
        }
    }
}

