package compilador;

import java.util.List;

final class Parser {
    private final List<Token> tokens;
    private int actual;

    Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    Programa parsear() {
        consumir(TokenType.PROGRAMA, "Se esperaba la palabra 'programa'");
        String nombre = consumir(TokenType.IDENTIFICADOR, "Se esperaba el nombre del programa").lexema;
        Bloque bloque = bloque();
        consumir(TokenType.EOF, "Se esperaba fin de archivo");
        return new Programa(nombre, bloque);
    }

    private Bloque bloque() {
        consumir(TokenType.LLAVE_ABRE, "Se esperaba '{'");
        Bloque bloque = new Bloque();
        while (!ver(TokenType.LLAVE_CIERRA) && !ver(TokenType.EOF)) {
            bloque.sentencias.add(sentencia());
        }
        consumir(TokenType.LLAVE_CIERRA, "Se esperaba '}'");
        return bloque;
    }

    private Sentencia sentencia() {
        if (ver(TokenType.LLAVE_ABRE)) {
            return bloque();
        }
        if (coincidir(TokenType.CONSTANTE)) {
            return declaracion(true, true);
        }
        if (ver(TokenType.ENTERO_TIPO) || ver(TokenType.DECIMAL_TIPO) || ver(TokenType.TEXTO_TIPO)) {
            return declaracion(false, true);
        }
        if (coincidir(TokenType.IMPRIMIR)) {
            consumir(TokenType.PARENTESIS_ABRE, "Se esperaba '('");
            Expresion expresion = expresion();
            consumir(TokenType.PARENTESIS_CIERRA, "Se esperaba ')'");
            consumir(TokenType.PUNTO_Y_COMA, "Se esperaba ';'");
            return new Imprimir(expresion);
        }
        if (coincidir(TokenType.SI)) {
            consumir(TokenType.PARENTESIS_ABRE, "Se esperaba '('");
            Expresion condicion = expresion();
            consumir(TokenType.PARENTESIS_CIERRA, "Se esperaba ')'");
            Sentencia entonces = sentencia();
            Sentencia sino = null;
            if (coincidir(TokenType.SINO)) {
                sino = sentencia();
            }
            return new Si(condicion, entonces, sino);
        }
        if (coincidir(TokenType.MIENTRAS)) {
            consumir(TokenType.PARENTESIS_ABRE, "Se esperaba '('");
            Expresion condicion = expresion();
            consumir(TokenType.PARENTESIS_CIERRA, "Se esperaba ')'");
            Sentencia cuerpo = sentencia();
            return new Mientras(condicion, cuerpo);
        }
        if (coincidir(TokenType.HACER)) {
            Sentencia cuerpo = sentencia();
            consumir(TokenType.MIENTRAS, "Se esperaba 'mientras' despues de 'hacer'");
            consumir(TokenType.PARENTESIS_ABRE, "Se esperaba '('");
            Expresion condicion = expresion();
            consumir(TokenType.PARENTESIS_CIERRA, "Se esperaba ')'");
            consumir(TokenType.PUNTO_Y_COMA, "Se esperaba ';'");
            return new HacerMientras(cuerpo, condicion);
        }
        if (coincidir(TokenType.PARA)) {
            consumir(TokenType.PARENTESIS_ABRE, "Se esperaba '('");
            Sentencia inicializacion = null;
            if (!ver(TokenType.PUNTO_Y_COMA)) {
                if (ver(TokenType.CONSTANTE) || ver(TokenType.ENTERO_TIPO) || ver(TokenType.DECIMAL_TIPO)
                        || ver(TokenType.TEXTO_TIPO)) {
                    boolean constante = coincidir(TokenType.CONSTANTE);
                    inicializacion = declaracion(constante, false);
                } else {
                    inicializacion = asignacionInterna();
                }
            }
            consumir(TokenType.PUNTO_Y_COMA, "Se esperaba ';'");
            Expresion condicion = null;
            if (!ver(TokenType.PUNTO_Y_COMA)) {
                condicion = expresion();
            }
            consumir(TokenType.PUNTO_Y_COMA, "Se esperaba ';'");
            Sentencia actualizacion = null;
            if (!ver(TokenType.PARENTESIS_CIERRA)) {
                actualizacion = asignacionInterna();
            }
            consumir(TokenType.PARENTESIS_CIERRA, "Se esperaba ')'");
            Sentencia cuerpo = sentencia();
            return new Para(inicializacion, condicion, actualizacion, cuerpo);
        }
        if (coincidir(TokenType.SEGUN)) {
            consumir(TokenType.PARENTESIS_ABRE, "Se esperaba '('");
            Expresion expresion = expresion();
            consumir(TokenType.PARENTESIS_CIERRA, "Se esperaba ')'");
            consumir(TokenType.LLAVE_ABRE, "Se esperaba '{'");
            Segun segun = new Segun(expresion);
            while (!ver(TokenType.LLAVE_CIERRA) && !ver(TokenType.EOF)) {
                if (coincidir(TokenType.CASO)) {
                    Literal literal = literal();
                    consumir(TokenType.DOS_PUNTOS, "Se esperaba ':'");
                    Caso caso = new Caso(literal);
                    while (!ver(TokenType.CASO) && !ver(TokenType.DEFECTO) && !ver(TokenType.LLAVE_CIERRA)) {
                        if (coincidir(TokenType.ROMPER)) {
                            consumir(TokenType.PUNTO_Y_COMA, "Se esperaba ';'");
                            caso.sentencias.add(new Romper());
                            break;
                        }
                        caso.sentencias.add(sentencia());
                    }
                    segun.casos.add(caso);
                } else if (coincidir(TokenType.DEFECTO)) {
                    consumir(TokenType.DOS_PUNTOS, "Se esperaba ':'");
                    Bloque defecto = new Bloque();
                    while (!ver(TokenType.LLAVE_CIERRA)) {
                        if (coincidir(TokenType.ROMPER)) {
                            consumir(TokenType.PUNTO_Y_COMA, "Se esperaba ';'");
                            defecto.sentencias.add(new Romper());
                            break;
                        }
                        defecto.sentencias.add(sentencia());
                    }
                    segun.defecto = defecto;
                } else {
                    errorActual("Se esperaba 'caso' o 'defecto'");
                }
            }
            consumir(TokenType.LLAVE_CIERRA, "Se esperaba '}'");
            return segun;
        }
        if (coincidir(TokenType.ROMPER)) {
            consumir(TokenType.PUNTO_Y_COMA, "Se esperaba ';'");
            return new Romper();
        }
        if (ver(TokenType.IDENTIFICADOR) && verSiguiente(TokenType.ASIGNAR)) {
            Sentencia asignacion = asignacionInterna();
            consumir(TokenType.PUNTO_Y_COMA, "Se esperaba ';'");
            return asignacion;
        }
        errorActual("Sentencia no reconocida");
        return null;
    }

    private Declaracion declaracion(boolean constante, boolean requierePuntoYComa) {
        TipoDato tipo = tipo();
        String nombre = consumir(TokenType.IDENTIFICADOR, "Se esperaba un identificador").lexema;
        Expresion inicializador = null;
        if (coincidir(TokenType.ASIGNAR)) {
            inicializador = expresion();
        }
        if (requierePuntoYComa) {
            consumir(TokenType.PUNTO_Y_COMA, "Se esperaba ';'");
        }
        return new Declaracion(tipo, constante, nombre, inicializador);
    }

    private Asignacion asignacionInterna() {
        String nombre = consumir(TokenType.IDENTIFICADOR, "Se esperaba un identificador").lexema;
        consumir(TokenType.ASIGNAR, "Se esperaba '='");
        Expresion expresion = expresion();
        return new Asignacion(nombre, expresion);
    }

    private TipoDato tipo() {
        if (coincidir(TokenType.ENTERO_TIPO)) {
            return TipoDato.ENTERO;
        }
        if (coincidir(TokenType.DECIMAL_TIPO)) {
            return TipoDato.DECIMAL;
        }
        if (coincidir(TokenType.TEXTO_TIPO)) {
            return TipoDato.TEXTO;
        }
        errorActual("Se esperaba un tipo de dato");
        return TipoDato.DESCONOCIDO;
    }

    private Literal literal() {
        if (coincidir(TokenType.ENTERO)) {
            return new Literal(Integer.parseInt(anterior().lexema), TipoDato.ENTERO);
        }
        if (coincidir(TokenType.DECIMAL)) {
            return new Literal(Double.parseDouble(anterior().lexema), TipoDato.DECIMAL);
        }
        if (coincidir(TokenType.TEXTO)) {
            return new Literal(anterior().lexema, TipoDato.TEXTO);
        }
        errorActual("Se esperaba un literal en 'caso'");
        return null;
    }

    private Expresion expresion() {
        return or();
    }

    private Expresion or() {
        Expresion expresion = and();
        while (coincidir(TokenType.OR)) {
            expresion = new Binaria("||", expresion, and());
        }
        return expresion;
    }

    private Expresion and() {
        Expresion expresion = igualdad();
        while (coincidir(TokenType.AND)) {
            expresion = new Binaria("&&", expresion, igualdad());
        }
        return expresion;
    }

    private Expresion igualdad() {
        Expresion expresion = comparacion();
        while (true) {
            if (coincidir(TokenType.IGUAL)) {
                expresion = new Binaria("==", expresion, comparacion());
            } else if (coincidir(TokenType.DIFERENTE)) {
                expresion = new Binaria("!=", expresion, comparacion());
            } else {
                break;
            }
        }
        return expresion;
    }

    private Expresion comparacion() {
        Expresion expresion = termino();
        while (true) {
            if (coincidir(TokenType.MENOR)) {
                expresion = new Binaria("<", expresion, termino());
            } else if (coincidir(TokenType.MENOR_IGUAL)) {
                expresion = new Binaria("<=", expresion, termino());
            } else if (coincidir(TokenType.MAYOR)) {
                expresion = new Binaria(">", expresion, termino());
            } else if (coincidir(TokenType.MAYOR_IGUAL)) {
                expresion = new Binaria(">=", expresion, termino());
            } else {
                break;
            }
        }
        return expresion;
    }

    private Expresion termino() {
        Expresion expresion = factor();
        while (true) {
            if (coincidir(TokenType.MAS)) {
                expresion = new Binaria("+", expresion, factor());
            } else if (coincidir(TokenType.MENOS)) {
                expresion = new Binaria("-", expresion, factor());
            } else {
                break;
            }
        }
        return expresion;
    }

    private Expresion factor() {
        Expresion expresion = unario();
        while (true) {
            if (coincidir(TokenType.POR)) {
                expresion = new Binaria("*", expresion, unario());
            } else if (coincidir(TokenType.DIV)) {
                expresion = new Binaria("/", expresion, unario());
            } else {
                break;
            }
        }
        return expresion;
    }

    private Expresion unario() {
        if (coincidir(TokenType.MENOS)) {
            return new Unary("-", unario());
        }
        if (coincidir(TokenType.NOT)) {
            return new Unary("!", unario());
        }
        return primario();
    }

    private Expresion primario() {
        if (coincidir(TokenType.ENTERO)) {
            return new Literal(Integer.parseInt(anterior().lexema), TipoDato.ENTERO);
        }
        if (coincidir(TokenType.DECIMAL)) {
            return new Literal(Double.parseDouble(anterior().lexema), TipoDato.DECIMAL);
        }
        if (coincidir(TokenType.TEXTO)) {
            return new Literal(anterior().lexema, TipoDato.TEXTO);
        }
        if (coincidir(TokenType.IDENTIFICADOR)) {
            return new Variable(anterior().lexema);
        }
        if (coincidir(TokenType.PARENTESIS_ABRE)) {
            Expresion expresion = expresion();
            consumir(TokenType.PARENTESIS_CIERRA, "Se esperaba ')'");
            return expresion;
        }
        errorActual("Expresion no valida");
        return null;
    }

    private Token consumir(TokenType tipo, String mensaje) {
        if (ver(tipo)) {
            return avanzar();
        }
        errorActual(mensaje);
        return null;
    }

    private boolean coincidir(TokenType tipo) {
        if (ver(tipo)) {
            avanzar();
            return true;
        }
        return false;
    }

    private boolean ver(TokenType tipo) {
        return actual().tipo == tipo;
    }

    private boolean verSiguiente(TokenType tipo) {
        if (actual + 1 >= tokens.size()) {
            return false;
        }
        return tokens.get(actual + 1).tipo == tipo;
    }

    private Token avanzar() {
        if (!ver(TokenType.EOF)) {
            actual++;
        }
        return anterior();
    }

    private Token actual() {
        return tokens.get(actual);
    }

    private Token anterior() {
        return tokens.get(actual - 1);
    }

    private void errorActual(String mensaje) {
        Token token = actual();
        throw new CompilerException("Sintactico", token.linea, token.columna, mensaje + ": " + token.tipo);
    }
}


