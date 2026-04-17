package compilador;

enum TokenType {
    EOF,
    IDENTIFICADOR,
    ENTERO,
    DECIMAL,
    TEXTO,

    PROGRAMA,
    ENTERO_TIPO,
    DECIMAL_TIPO,
    TEXTO_TIPO,
    CONSTANTE,
    SI,
    SINO,
    MIENTRAS,
    HACER,
    PARA,
    SEGUN,
    CASO,
    DEFECTO,
    ROMPER,
    IMPRIMIR,
    LEER,        // NUEVO: lectura desde teclado

    MAS,
    MENOS,
    POR,
    DIV,
    MODULO,      // NUEVO: operador %
    ASIGNAR,
    IGUAL,
    DIFERENTE,
    MENOR,
    MENOR_IGUAL,
    MAYOR,
    MAYOR_IGUAL,
    AND,
    OR,
    NOT,

    PUNTO_Y_COMA,
    COMA,
    DOS_PUNTOS,
    PARENTESIS_ABRE,
    PARENTESIS_CIERRA,
    LLAVE_ABRE,
    LLAVE_CIERRA
}