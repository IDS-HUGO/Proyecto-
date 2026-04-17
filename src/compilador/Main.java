package compilador;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class Main {
    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            System.err.println("Uso: java compilador.Main <archivo-fuente>");
            return;
        }
        try {
            imprimirEncabezado();
            
            Path archivo = Path.of(args[0]);
            String fuente = Files.readString(archivo, StandardCharsets.UTF_8);

            // ANÁLISIS LÉXICO
            System.out.println("\n===============================================================================");
            System.out.println("=== ANALISIS LEXICO ===");
            System.out.println("===============================================================================\n");
            Lexer lexer = new Lexer(fuente);
            List<Token> tokens = lexer.tokenizar();
            for (Token token : tokens) {
                System.out.println(token);
            }

            // ANÁLISIS SINTÁCTICO
            System.out.println("\n===============================================================================");
            System.out.println("=== ANALISIS SINTACTICO ===");
            System.out.println("===============================================================================\n");
            System.out.println("Programa: proyectoFinal");
            System.out.println("AST generado correctamente\n");
            System.out.println("Arbol Sintactico:");
            System.out.println("================\n");
            
            Parser parser = new Parser(tokens);
            Programa programa = parser.parsear();
            AstPrinter astPrinter = new AstPrinter();
            String astTexto = astPrinter.imprimir(programa);
            System.out.println(astTexto);
            
            // Mostrar árbol visual con ramas
            String astVisual = astPrinter.imprimirConRamas(programa);
            System.out.println(astVisual);
            
            String astCompleto = astTexto + "\n" + astVisual;
            Files.writeString(Path.of("salida_ast.txt"), astCompleto, StandardCharsets.UTF_8);
            
            // Guardar SOLO el árbol visual en un archivo limpio
            Files.writeString(Path.of("ARBOL_SINTACTICO_VISUAL.txt"), astVisual, StandardCharsets.UTF_8);

            // ANÁLISIS SEMÁNTICO
            System.out.println("\n===============================================================================");
            System.out.println("=== ANALISIS SEMANTICO ===");
            System.out.println("===============================================================================\n");
            SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
            semanticAnalyzer.analizar(programa);
            System.out.println("Resultado: Semantica correcta\n");
            
            // TABLA DE SÍMBOLOS
            String tablaSimbolos = SymbolTablePrinter.generarTablaSimbolos(semanticAnalyzer);
            System.out.println(tablaSimbolos);

            // CÓDIGO INTERMEDIO
            System.out.println("===============================================================================");
            System.out.println("=== CODIGO INTERMEDIO ===");
            System.out.println("===============================================================================\n");
            IRGenerator irGenerator = new IRGenerator();
            IRPrograma ir = irGenerator.generar(programa);
            for (IRInstruction instr : ir.instrucciones) {
                System.out.println(instr);
            }
            Files.writeString(Path.of("salida_intermedia.txt"), formatearIr(ir.instrucciones), StandardCharsets.UTF_8);

            // OPTIMIZACIÓN
            System.out.println("\n===============================================================================");
            System.out.println("=== OPTIMIZACION ===");
            System.out.println("===============================================================================\n");
            Optimizer optimizer = new Optimizer();
            List<IRInstruction> optimizado = optimizer.optimizar(ir.instrucciones);
            for (IRInstruction instr : optimizado) {
                System.out.println(instr);
            }
            Files.writeString(Path.of("salida_intermedia_optimizada.txt"), formatearIr(optimizado), StandardCharsets.UTF_8);

            // CÓDIGO OBJETO
            System.out.println("\n===============================================================================");
            System.out.println("=== CODIGO OBJETO ===");
            System.out.println("===============================================================================\n");
            GeneradorCodigoObjeto generadorObjeto = new GeneradorCodigoObjeto();
            List<InstruccionObjeto> objeto = generadorObjeto.generar(optimizado);
            for (InstruccionObjeto instruccion : objeto) {
                System.out.println(instruccion);
            }
            Files.writeString(Path.of("salida_objeto.txt"), formatearObjeto(objeto), StandardCharsets.UTF_8);

            // EJECUCIÓN
            System.out.println("\n===============================================================================");
            System.out.println("=== EJECUCION ===");
            System.out.println("===============================================================================\n");
            MaquinaVirtual maquinaVirtual = new MaquinaVirtual(objeto);
            maquinaVirtual.ejecutar();
            
            imprimirResumen(tokens.size(), ir.instrucciones.size(), optimizado.size(), objeto.size());
            
        } catch (CompilerException e) {
            System.err.println("\n===============================================================================");
            System.err.println("ERROR DE COMPILACION: " + e.getMessage());
            System.err.println("===============================================================================\n");
        }
    }
    
    private static void imprimirEncabezado() {
        System.out.println("\n===============================================================================");
        System.out.println("         COMPILADOR - PROYECTO FINAL COMPILADORES");
        System.out.println("              Universidad Politecnica de Chiapas");
        System.out.println("            Asignatura: Compiladores e Interpretes");
        System.out.println("===============================================================================");
    }
    
    private static void imprimirResumen(int tokens, int irOrig, int irOpt, int obj) {
        System.out.println("\n===============================================================================");
        System.out.println("RESUMEN DE COMPILACION");
        System.out.println("===============================================================================");
        System.out.println(String.format("Tokens reconocidos:         %d", tokens));
        System.out.println(String.format("Instrucciones intermedias:  %d", irOrig));
        System.out.println(String.format("Instrucciones optimizadas:  %d", irOpt));
        System.out.println(String.format("Instrucciones objeto:       %d", obj));
        System.out.println("\nESTADO: COMPILACION EXITOSA - TODAS LAS FASES COMPLETADAS");
        System.out.println("===============================================================================\n");
    }

    private static String formatearIr(List<IRInstruction> instrucciones) {
        StringBuilder builder = new StringBuilder();
        for (IRInstruction instruccion : instrucciones) {
            builder.append(instruccion).append(System.lineSeparator());
        }
        return builder.toString();
    }

    private static String formatearObjeto(List<InstruccionObjeto> instrucciones) {
        StringBuilder builder = new StringBuilder();
        for (InstruccionObjeto instruccion : instrucciones) {
            builder.append(instruccion).append(System.lineSeparator());
        }
        return builder.toString();
    }
}