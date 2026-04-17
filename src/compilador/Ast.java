package compilador;

import java.util.ArrayList;
import java.util.List;

enum TipoDato {
    ENTERO,
    DECIMAL,
    TEXTO,
    BOOLEANO,
    VACIO,
    DESCONOCIDO;

    boolean esNumerico() { return this == ENTERO || this == DECIMAL; }
}

abstract class Nodo { }

final class Programa extends Nodo {
    final String nombre;
    final Bloque bloque;
    Programa(String nombre, Bloque bloque) { this.nombre = nombre; this.bloque = bloque; }
}

abstract class Sentencia extends Nodo { }

final class Bloque extends Sentencia {
    final List<Sentencia> sentencias = new ArrayList<>();
}

final class Declaracion extends Sentencia {
    final TipoDato tipo;
    final boolean constante;
    final String nombre;
    final Expresion inicializador;
    Declaracion(TipoDato tipo, boolean constante, String nombre, Expresion inicializador) {
        this.tipo = tipo; this.constante = constante;
        this.nombre = nombre; this.inicializador = inicializador;
    }
}

final class Asignacion extends Sentencia {
    final String nombre;
    final Expresion expresion;
    Asignacion(String nombre, Expresion expresion) { this.nombre = nombre; this.expresion = expresion; }
}

final class Imprimir extends Sentencia {
    final Expresion expresion;
    Imprimir(Expresion expresion) { this.expresion = expresion; }
}

final class Si extends Sentencia {
    final Expresion condicion;
    final Sentencia entonces;
    final Sentencia sino;
    Si(Expresion condicion, Sentencia entonces, Sentencia sino) {
        this.condicion = condicion; this.entonces = entonces; this.sino = sino;
    }
}

final class Mientras extends Sentencia {
    final Expresion condicion;
    final Sentencia cuerpo;
    Mientras(Expresion condicion, Sentencia cuerpo) { this.condicion = condicion; this.cuerpo = cuerpo; }
}

final class HacerMientras extends Sentencia {
    final Sentencia cuerpo;
    final Expresion condicion;
    HacerMientras(Sentencia cuerpo, Expresion condicion) { this.cuerpo = cuerpo; this.condicion = condicion; }
}

final class Para extends Sentencia {
    final Sentencia inicializacion;
    final Expresion condicion;
    final Sentencia actualizacion;
    final Sentencia cuerpo;
    Para(Sentencia inicializacion, Expresion condicion, Sentencia actualizacion, Sentencia cuerpo) {
        this.inicializacion = inicializacion; this.condicion = condicion;
        this.actualizacion = actualizacion; this.cuerpo = cuerpo;
    }
}

final class Segun extends Sentencia {
    final Expresion expresion;
    final List<Caso> casos = new ArrayList<>();
    Bloque defecto;
    Segun(Expresion expresion) { this.expresion = expresion; }
}

final class Caso {
    final Literal valor;
    final List<Sentencia> sentencias = new ArrayList<>();
    Caso(Literal valor) { this.valor = valor; }
}

final class Romper extends Sentencia { }

// ── NUEVO: nodo para leer(prompt) ──────────────────────────────────────────
final class LeerExpr extends Expresion {
    final String prompt;   // texto del mensaje al usuario (puede ser null)
    LeerExpr(String prompt) { this.prompt = prompt; }
}
// ───────────────────────────────────────────────────────────────────────────

abstract class Expresion extends Nodo { }

final class Literal extends Expresion {
    final Object valor;
    final TipoDato tipo;
    Literal(Object valor, TipoDato tipo) { this.valor = valor; this.tipo = tipo; }
}

final class Variable extends Expresion {
    final String nombre;
    Variable(String nombre) { this.nombre = nombre; }
}

final class Unary extends Expresion {
    final String operador;
    final Expresion expresion;
    Unary(String operador, Expresion expresion) { this.operador = operador; this.expresion = expresion; }
}

final class Binaria extends Expresion {
    final String operador;
    final Expresion izquierda;
    final Expresion derecha;
    Binaria(String operador, Expresion izquierda, Expresion derecha) {
        this.operador = operador; this.izquierda = izquierda; this.derecha = derecha;
    }
}