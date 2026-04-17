package compilador;

import java.util.*;

public class SymbolTablePrinter {
    
    public static String generarTablaSimbolos(SemanticAnalyzer analyzer) {
        StringBuilder sb = new StringBuilder();
        
        sb.append("\n===============================================================================\n");
        sb.append("TABLA DE SIMBOLOS\n");
        sb.append("===============================================================================\n\n");
        
        // Encabezado de tabla
        sb.append(String.format("%-25s | %-15s | %-20s | %-10s | %-12s\n",
                "Lexema", "Tipo Token", "Tipo Dato", "Linea", "Reservada"));
        sb.append("-".repeat(90)).append("\n");
        
        // Palabras reservadas del lenguaje
        Map<String, String> palabrasReservadas = new LinkedHashMap<>();
        palabrasReservadas.put("programa", "KEYWORD");
        palabrasReservadas.put("entero", "KEYWORD");
        palabrasReservadas.put("decimal", "KEYWORD");
        palabrasReservadas.put("texto", "KEYWORD");
        palabrasReservadas.put("constante", "KEYWORD");
        palabrasReservadas.put("si", "KEYWORD");
        palabrasReservadas.put("sino", "KEYWORD");
        palabrasReservadas.put("mientras", "KEYWORD");
        palabrasReservadas.put("hacer", "KEYWORD");
        palabrasReservadas.put("para", "KEYWORD");
        palabrasReservadas.put("segun", "KEYWORD");
        palabrasReservadas.put("caso", "KEYWORD");
        palabrasReservadas.put("defecto", "KEYWORD");
        palabrasReservadas.put("romper", "KEYWORD");
        palabrasReservadas.put("imprimir", "KEYWORD");
        
        // Mostrar palabras reservadas
        for (Map.Entry<String, String> entry : palabrasReservadas.entrySet()) {
            sb.append(String.format("%-25s | %-15s | %-20s | %-10s | %-12s\n",
                    entry.getKey(),
                    entry.getValue(),
                    "Palabra Reservada",
                    "0",
                    "Si"));
        }
        
        sb.append("-".repeat(90)).append("\n");
        
        // Variables y constantes encontradas (desde el analyzer)
        Set<String> varsEncontradas = analyzer.obtenerVariables();
        for (String var : varsEncontradas) {
            String tipo = analyzer.obtenerTipo(var);
            String marca = analyzer.esConstante(var) ? "Si" : "No";
            sb.append(String.format("%-25s | %-15s | %-20s | %-10s | %-12s\n",
                    var,
                    "ID",
                    tipo != null ? tipo : "Desconocido",
                    "0",
                    marca));
        }
        
        sb.append("\n===============================================================================\n");
        sb.append(String.format("ESTADISTICAS: %d palabras reservadas, %d identificadores\n",
                palabrasReservadas.size(), varsEncontradas.size()));
        sb.append("===============================================================================\n\n");
        
        return sb.toString();
    }
}
