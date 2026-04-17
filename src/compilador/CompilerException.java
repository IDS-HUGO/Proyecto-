package compilador;

final class CompilerException extends RuntimeException {
    CompilerException(String etapa, int linea, int columna, String mensaje) {
        super("[" + etapa + "] linea " + linea + ", columna " + columna + ": " + mensaje);
    }
}


