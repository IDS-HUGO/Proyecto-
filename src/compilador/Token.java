package compilador;

final class Token {
    final TokenType tipo;
    final String lexema;
    final int linea;
    final int columna;

    Token(TokenType tipo, String lexema, int linea, int columna) {
        this.tipo = tipo;
        this.lexema = lexema;
        this.linea = linea;
        this.columna = columna;
    }

    @Override
    public String toString() {
        return tipo + "('" + lexema + "')@" + linea + ":" + columna;
    }
}


