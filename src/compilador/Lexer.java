package compilador;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Lexer {
    private static final Map<String, TokenType> PALABRAS = new HashMap<>();

    static {
        PALABRAS.put("programa", TokenType.PROGRAMA);
        PALABRAS.put("entero", TokenType.ENTERO_TIPO);
        PALABRAS.put("decimal", TokenType.DECIMAL_TIPO);
        PALABRAS.put("texto", TokenType.TEXTO_TIPO);
        PALABRAS.put("constante", TokenType.CONSTANTE);
        PALABRAS.put("si", TokenType.SI);
        PALABRAS.put("sino", TokenType.SINO);
        PALABRAS.put("mientras", TokenType.MIENTRAS);
        PALABRAS.put("hacer", TokenType.HACER);
        PALABRAS.put("para", TokenType.PARA);
        PALABRAS.put("segun", TokenType.SEGUN);
        PALABRAS.put("caso", TokenType.CASO);
        PALABRAS.put("defecto", TokenType.DEFECTO);
        PALABRAS.put("romper", TokenType.ROMPER);
        PALABRAS.put("imprimir", TokenType.IMPRIMIR);
    }

    private final String fuente;
    private final List<Token> tokens = new ArrayList<>();
    private int indice;
    private int linea = 1;
    private int columna = 1;

    Lexer(String fuente) {
        this.fuente = fuente;
    }

    List<Token> tokenizar() {
        while (!fin()) {
            int inicioColumna = columna;
            char actual = avanzar();
            switch (actual) {
                case ' ', '\r', '\t' -> {
                }
                case '\n' -> {
                    linea++;
                    columna = 1;
                }
                case '+' -> agregar(TokenType.MAS, "+", inicioColumna);
                case '-' -> agregar(TokenType.MENOS, "-", inicioColumna);
                case '*' -> agregar(TokenType.POR, "*", inicioColumna);
                case '/' -> {
                    if (coincidir('/')) {
                        while (!fin() && ver() != '\n') {
                            avanzar();
                        }
                    } else {
                        agregar(TokenType.DIV, "/", inicioColumna);
                    }
                }
                case '=' -> {
                    if (coincidir('=')) {
                        agregar(TokenType.IGUAL, "==", inicioColumna);
                    } else {
                        agregar(TokenType.ASIGNAR, "=", inicioColumna);
                    }
                }
                case '!' -> {
                    if (coincidir('=')) {
                        agregar(TokenType.DIFERENTE, "!=", inicioColumna);
                    } else {
                        agregar(TokenType.NOT, "!", inicioColumna);
                    }
                }
                case '<' -> {
                    if (coincidir('=')) {
                        agregar(TokenType.MENOR_IGUAL, "<=", inicioColumna);
                    } else {
                        agregar(TokenType.MENOR, "<", inicioColumna);
                    }
                }
                case '>' -> {
                    if (coincidir('=')) {
                        agregar(TokenType.MAYOR_IGUAL, ">=", inicioColumna);
                    } else {
                        agregar(TokenType.MAYOR, ">", inicioColumna);
                    }
                }
                case '&' -> {
                    if (coincidir('&')) {
                        agregar(TokenType.AND, "&&", inicioColumna);
                    } else {
                        error("Se esperaba '&' para '&&'");
                    }
                }
                case '|' -> {
                    if (coincidir('|')) {
                        agregar(TokenType.OR, "||", inicioColumna);
                    } else {
                        error("Se esperaba '|' para '||'");
                    }
                }
                case ';' -> agregar(TokenType.PUNTO_Y_COMA, ";", inicioColumna);
                case ',' -> agregar(TokenType.COMA, ",", inicioColumna);
                case ':' -> agregar(TokenType.DOS_PUNTOS, ":", inicioColumna);
                case '(' -> agregar(TokenType.PARENTESIS_ABRE, "(", inicioColumna);
                case ')' -> agregar(TokenType.PARENTESIS_CIERRA, ")", inicioColumna);
                case '{' -> agregar(TokenType.LLAVE_ABRE, "{", inicioColumna);
                case '}' -> agregar(TokenType.LLAVE_CIERRA, "}", inicioColumna);
                case '"' -> leerCadena(inicioColumna);
                default -> {
                    if (Character.isDigit(actual)) {
                        leerNumero(actual, inicioColumna);
                    } else if (esInicioIdentificador(actual)) {
                        leerIdentificador(actual, inicioColumna);
                    } else {
                        error("Caracter inesperado: '" + actual + "'");
                    }
                }
            }
        }
        tokens.add(new Token(TokenType.EOF, "", linea, columna));
        return tokens;
    }

    private void leerCadena(int inicioColumna) {
        StringBuilder builder = new StringBuilder();
        while (!fin() && ver() != '"') {
            char actual = avanzar();
            if (actual == '\n') {
                linea++;
                columna = 1;
            }
            if (actual == '\\' && !fin()) {
                char escapado = avanzar();
                switch (escapado) {
                    case 'n' -> builder.append('\n');
                    case 't' -> builder.append('\t');
                    case '"' -> builder.append('"');
                    case '\\' -> builder.append('\\');
                    default -> builder.append(escapado);
                }
            } else {
                builder.append(actual);
            }
        }
        if (fin()) {
            error("Cadena sin cerrar");
        }
        avanzar();
        agregar(TokenType.TEXTO, builder.toString(), inicioColumna);
    }

    private void leerNumero(char inicial, int inicioColumna) {
        StringBuilder builder = new StringBuilder();
        builder.append(inicial);
        boolean decimal = false;
        while (!fin()) {
            char actual = ver();
            if (Character.isDigit(actual)) {
                builder.append(avanzar());
            } else if (actual == '.' && !decimal) {
                decimal = true;
                builder.append(avanzar());
            } else {
                break;
            }
        }
        agregar(decimal ? TokenType.DECIMAL : TokenType.ENTERO, builder.toString(), inicioColumna);
    }

    private void leerIdentificador(char inicial, int inicioColumna) {
        StringBuilder builder = new StringBuilder();
        builder.append(inicial);
        while (!fin() && esParteIdentificador(ver())) {
            builder.append(avanzar());
        }
        String lexema = builder.toString();
        TokenType tipo = PALABRAS.getOrDefault(lexema, TokenType.IDENTIFICADOR);
        agregar(tipo, lexema, inicioColumna);
    }

    private boolean esInicioIdentificador(char c) {
        return Character.isLetter(c) || c == '_';
    }

    private boolean esParteIdentificador(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private void agregar(TokenType tipo, String lexema, int inicioColumna) {
        tokens.add(new Token(tipo, lexema, linea, inicioColumna));
    }

    private boolean coincidir(char esperado) {
        if (fin() || fuente.charAt(indice) != esperado) {
            return false;
        }
        indice++;
        columna++;
        return true;
    }

    private char avanzar() {
        char c = fuente.charAt(indice++);
        columna++;
        return c;
    }

    private char ver() {
        return fuente.charAt(indice);
    }

    private boolean fin() {
        return indice >= fuente.length();
    }

    private void error(String mensaje) {
        throw new CompilerException("Lexico", linea, columna, mensaje);
    }
}


