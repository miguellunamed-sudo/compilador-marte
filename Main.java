import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Main.java
 * Punto de entrada del compilador "Marte".
 * Integra todas las fases: Léxico, Sintáctico, Semántico, Código Intermedio,
 * Optimización, Código Objeto (Aho + 8086), exportación de archivos por fase
 * (.dep, .tok, .tab, .ast, .sem, .ci, .opt, _costos.txt, .asm) e Intérprete.
 */
public class Main {

    public static void main(String[] args) {
        java.util.Scanner consoleInput = new java.util.Scanner(System.in);
        String fuente = "";
        String rutaFuente = "Consola Directa";

        System.out.println("═".repeat(60));
        System.out.println("              COMPILADOR MARTE - ENTRADA DE DATOS");
        System.out.println("═".repeat(60));
        System.out.println(" Seleccione el modo de entrada de código:");
        System.out.println("  1. Leer desde archivo (progfte.txt)");
        System.out.println("  2. Introducir código manualmente por Consola");
        System.out.print(" Opción (1/2): ");

        String opcion = consoleInput.nextLine().trim();

        if (opcion.equals("2")) {
            System.out.println("\n Escriba o pegue el código fuente.");
            System.out.println(" Escriba 'FIN' en una línea nueva o presione Ctrl+D para terminar la lectura:\n");
            StringBuilder sb = new StringBuilder();
            while (consoleInput.hasNextLine()) {
                String linea = consoleInput.nextLine();
                if (linea.trim().equals("FIN")) {
                    break;
                }
                sb.append(linea).append("\n");
            }
            fuente = sb.toString();
        } else {
            rutaFuente = (args.length > 0) ? args[0] : "progfte.txt";
            try {
                fuente = new String(Files.readAllBytes(Paths.get(rutaFuente)));
            } catch (IOException e) {
                System.err.println("No se pudo leer el archivo: " + rutaFuente);
                System.err.println("  → " + e.getMessage());
                return;
            }
        }

        String nombreBase = rutaFuente.endsWith(".txt")
                ? rutaFuente.substring(0, rutaFuente.lastIndexOf('.'))
                : "salida_consola";

        System.out.println("\n" + "═".repeat(60));
        System.out.println("  Compilador Marte  |  Origen: " + rutaFuente);
        System.out.println("═".repeat(60));

        // ── 1. Análisis léxico ───────────────────────────────────────────────
        System.out.println("\n▶  FASE 1 ANALISIS LEXICO");
        System.out.println("─".repeat(60));

        Scanner scanner = new Scanner(fuente);
        List<Token> tokens = scanner.scanTokens();

        System.out.printf("  %-20s | %-25s | %s%n", "LEXEMA", "TOKEN", "REF");
        System.out.println("  " + "─".repeat(56));
        for (Token t : tokens) {
            if (t.tipo == TipoToken.EOF) continue;
            System.out.printf("  %-20s | %-25s | %d%n",
                    t.lexema, t.tipo, t.ref);
        }

        // Exportar archivos de Fase 1 (.dep y .tok)
        exportarDepurado(fuente, nombreBase + ".dep");
        exportarTokens(tokens, nombreBase + ".tok");

        // ── 2. Pre-cargar tabla de símbolos ──────────────────────────────────
        TablaSimbolos tabla = new TablaSimbolos();
        for (Token t : tokens) {
            if (t.tipo == TipoToken.IDENTIFICADOR) {
                tabla.registrar(t.lexema, t.ref, t.linea);
            }
        }

        // ── 3. Análisis sintáctico ───────────────────────────────────────────
        System.out.println("\n▶  FASE 2 ANALISIS SINTACTICO");
        System.out.println("─".repeat(60));

        Parser parser = new Parser(tokens, tabla);
        NodoAST.Programa ast = parser.parsear();
        List<ErrorSintactico> erroresSint = parser.errores();

        if (erroresSint.isEmpty()) {
            System.out.println("  ✓  Análisis sintáctico completado sin errores.");
        } else {
            System.out.println("  ✗  Se encontraron " + erroresSint.size() + " error(es) sintáctico(s):");
            for (ErrorSintactico e : erroresSint) {
                System.out.println("     " + e);
            }
        }

        // ── 4. Semántico, Intermedio, Optimización y Código Objeto ───────────
        System.out.println("\n▶  FASE 3 ANALISIS SEMANTICO");
        System.out.println("─".repeat(60));

        AnalizadorSemantico semantico = null;
        GeneradorCodigoIntermedio intermedio = null;
        OptimizadorCodigo optimizador = null;
        GeneradorCodigoObjeto objeto = null;

        if (erroresSint.isEmpty() && ast != null) {
            semantico = new AnalizadorSemantico(ast, tabla);
            semantico.analizar();

            // Exportar reporte semántico (.sem)
            try {
                semantico.guardarArchivoSem(nombreBase + ".sem");
            } catch (IOException e) {
                System.err.println("  ✗  No se pudo escribir " + nombreBase + ".sem: " + e.getMessage());
            }

            if (!semantico.hayErrores()) {
                System.out.println("\n  ✓  Análisis semántico completado sin errores.");

                // ── FASE 4A: GENERACIÓN DE CÓDIGO INTERMEDIO ─────────────────
                System.out.println("\n▶  FASE 4A GENERACION DE CODIGO INTERMEDIO");
                System.out.println("─".repeat(60));
                intermedio = new GeneradorCodigoIntermedio(ast);
                intermedio.generar();
                intermedio.imprimirResultados();

                // ── FASE 4B: OPTIMIZACIÓN DE CÓDIGO INTERMEDIO ───────────────
                optimizador = new OptimizadorCodigo(intermedio.getCuadruplos());
                optimizador.optimizar();
                optimizador.imprimirComparativa();

                // ── FASE 5: GENERACIÓN DE CÓDIGO OBJETO (AHO + 8086) ─────────
                System.out.println("\n▶  FASE 5 GENERACION DE CODIGO OBJETO");
                System.out.println("─".repeat(60));
                objeto = new GeneradorCodigoObjeto(optimizador.getOptimizados(), tabla);
                objeto.generar();
                objeto.imprimirResultados();

            } else {
                System.out.println("\n  ✗  Se encontraron errores semánticos:");
                semantico.imprimirErrores();
            }
        } else {
            System.out.println("  ⚠  Análisis semántico omitido debido a errores sintácticos previos.");
        }

        // ── 5. Tabla de Símbolos (Consola + Archivo .tab) ────────────────────
        tabla.imprimir();
        exportarTablaSimbolos(tabla, nombreBase + ".tab");

        // ── 6. Resumen final y Generación de Archivos Restantes ──────────────
        System.out.println("\n▶  RESUMEN FINAL Y GENERACION DE ARCHIVOS");
        System.out.println("─".repeat(60));

        boolean compilacionExitosa = erroresSint.isEmpty() && (semantico != null && !semantico.hayErrores());

        if (compilacionExitosa) {
            String rutaAST    = nombreBase + ".ast";
            String rutaCI     = nombreBase + ".ci";
            String rutaOPT    = nombreBase + ".opt";
            String rutaASM    = nombreBase + ".asm";
            String rutaCostos = nombreBase + "_costos.txt";

            try {
                // Guardar AST (.ast)
                try (PrintStream fileOut = new PrintStream(rutaAST)) {
                    PrintStream consoleOut = System.out;
                    System.setOut(fileOut);
                    if (ast != null) ast.imprimir("", true);
                    System.setOut(consoleOut);
                }

                // Guardar Código Intermedio (.ci)
                if (intermedio != null) {
                    exportarCodigoIntermedio(intermedio, rutaCI);
                }

                // Guardar Código Optimizado (.opt)
                if (optimizador != null) {
                    optimizador.guardarArchivoOpt(rutaOPT);
                }

                // Guardar Código Objeto (.asm y _costos.txt)
                if (objeto != null) {
                    objeto.guardarArchivoAsm(rutaASM);
                    objeto.guardarArchivoCostos(rutaCostos);
                }

                System.out.println("  ✓  Compilación exitosa. Archivos generados:");
                System.out.println("     • Léxico (Depurado):   " + nombreBase + ".dep");
                System.out.println("     • Léxico (Tokens):     " + nombreBase + ".tok");
                System.out.println("     • Tabla de Símbolos:   " + nombreBase + ".tab");
                System.out.println("     • Sintáctico (AST):    " + rutaAST);
                System.out.println("     • Semántico (Pila):    " + nombreBase + ".sem");
                System.out.println("     • Intermedio (TAC/Q):  " + rutaCI);
                System.out.println("     • Optimizado (TAC/Q):  " + rutaOPT);
                System.out.println("     • Objeto (Aho/Costos): " + rutaCostos);
                System.out.println("     • Objeto (8086 ASM):   " + rutaASM);

            } catch (IOException e) {
                System.err.println("  ✗  Error al generar los archivos de salida: " + e.getMessage());
            }

            // ── 7. Ejecución en tiempo real (Intérprete) ─────────────────────
            Interprete interprete = new Interprete(ast);
            interprete.ejecutar();

        } else {
            String rutaErr = nombreBase + ".err";
            exportarErrores(erroresSint, semantico, rutaErr);
            System.out.println("  ✗  La compilación falló.");
            System.out.println("  ✓  Reporte de errores guardado en: " + rutaErr);
            System.out.println("  (Los archivos .ast, .ci, .opt, .asm y _costos.txt NO se generaron)");
        }
        System.out.println("═".repeat(60));
    }

    // ════════════════════════════════════════════════════════════════════════
    //  MÉTODOS AUXILIARES DE EXPORTACIÓN DE ARCHIVOS POR FASE
    // ════════════════════════════════════════════════════════════════════════

    private static void exportarDepurado(String fuente, String ruta) {
        String sinMulti = fuente.replaceAll("\\|\\|\\|[\\s\\S]*?\\|\\|\\|", " ");
        String sinLinea = sinMulti.replaceAll("//.*", " ");
        String depurado = sinLinea.replaceAll("\\s+", " ").trim();
        try (PrintWriter out = new PrintWriter(new FileWriter(ruta))) {
            out.println(depurado);
        } catch (IOException e) {
            System.err.println("  ✗  Error al guardar " + ruta + ": " + e.getMessage());
        }
    }

    private static void exportarTokens(List<Token> tokens, String ruta) {
        try (PrintWriter out = new PrintWriter(new FileWriter(ruta))) {
            out.printf("%-20s | %-25s | %-6s | %s%n", "LEXEMA", "TOKEN", "REF", "LINEA");
            out.println("-".repeat(65));
            for (Token t : tokens) {
                if (t.tipo == TipoToken.EOF) continue;
                out.printf("%-20s | %-25s | %-6d | %d%n",
                        t.lexema, t.tipo, t.ref, t.linea);
            }
        } catch (IOException e) {
            System.err.println("  ✗  Error al guardar " + ruta + ": " + e.getMessage());
        }
    }

    private static void exportarTablaSimbolos(TablaSimbolos tabla, String ruta) {
        try (PrintWriter out = new PrintWriter(new FileWriter(ruta))) {
            out.println("==========================================================");
            out.println("              TABLA DE SIMBOLOS - COMPILADOR MARTE");
            out.println("==========================================================");
            out.printf("  %-15s | %-8s | %-8s | %s%n",
                    "NOMBRE", "REF", "TIPO", "LINEA DECL.");
            out.println("  " + "-".repeat(52));
            for (TablaSimbolos.Entrada e : tabla.entradas()) {
                out.println(e);
            }
            out.println("==========================================================");
        } catch (IOException e) {
            System.err.println("  ✗  Error al guardar " + ruta + ": " + e.getMessage());
        }
    }

    private static void exportarCodigoIntermedio(GeneradorCodigoIntermedio intermedio, String ruta) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(ruta))) {
            out.println("==========================================================");
            out.println("            CODIGO DE TRES DIRECCIONES (TAC)");
            out.println("==========================================================");
            for (String c : intermedio.getCodigoTAC()) {
                out.println("  " + c);
            }
            out.println("\n==========================================================");
            out.println("                      CUADRUPLOS");
            out.println("==========================================================");
            out.printf("  %-8s | %-12s | %-12s | %s%n", "OP", "ARG1", "ARG2", "RESULTADO");
            out.println("  " + "-".repeat(52));
            for (GeneradorCodigoIntermedio.Cuadruplo q : intermedio.getCuadruplos()) {
                out.println("  " + q);
            }
            out.println("==========================================================");
        }
    }

    private static void exportarErrores(List<ErrorSintactico> erroresSint, AnalizadorSemantico semantico, String ruta) {
        try (PrintWriter out = new PrintWriter(new FileWriter(ruta))) {
            out.println("==========================================================");
            out.println("           REPORTE DE ERRORES DE COMPILACION");
            out.println("==========================================================");
            if (!erroresSint.isEmpty()) {
                out.println("\n[ERRORES SINTACTICOS]");
                for (ErrorSintactico e : erroresSint) {
                    out.println("  " + e);
                }
            }
            if (semantico != null && semantico.hayErrores()) {
                out.println("\n[ERRORES SEMANTICOS]");
                PrintStream errOrig = System.err;
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                System.setErr(new PrintStream(baos));
                semantico.imprimirErrores();
                System.setErr(errOrig);
                out.print(baos.toString());
            }
        } catch (IOException e) {
            System.err.println("  ✗  Error al guardar " + ruta + ": " + e.getMessage());
        }
    }
}