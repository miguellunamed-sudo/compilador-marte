import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.*;

/**
 * GeneradorCodigoObjeto.java
 * ──────────────────────────────────────────────────────────────────────────────
 * Fase final del Compilador Marte:
 *  1) Genera Código Objeto abstracto (modelo de registros estilo Aho) y su
 *     Tabla de Costos.
 *  2) Genera código ensamblador 8086 (.asm) compatible con MASM 6.11 y EMU8086,
 *     integrando la librería externa de macros (macros.inc).
 * ──────────────────────────────────────────────────────────────────────────────
 */
public class GeneradorCodigoObjeto {

    private final List<GeneradorCodigoIntermedio.Cuadruplo> cuadruplos;
    private final TablaSimbolos tablaSimbolos;

    // Para Código Objeto estilo Aho y Tabla de Costos
    private final List<FilaCosto> tablaCostos = new ArrayList<>();
    private int costoTotal = 0;

    // Para Ensamblador 8086 (MASM / EMU8086)
    private final StringBuilder codigoAsm = new StringBuilder();
    private final Set<String> temporales = new LinkedHashSet<>();
    private final Map<String, String> cadenasLiterales = new LinkedHashMap<>();
    private int contadorCadenas = 1;
    private int contadorEtiquetasAsm = 1;

    // Palabras reservadas de 8086 para evitar colisiones con nombres de variables
    private static final Set<String> RESERVADAS_8086 = new HashSet<>(Arrays.asList(
            "ax", "bx", "cx", "dx", "si", "di", "sp", "bp",
            "al", "ah", "bl", "bh", "cl", "ch", "dl", "dh",
            "cs", "ds", "es", "ss", "add", "sub", "mul", "div",
            "mov", "cmp", "jmp", "end", "data", "code", "stack",
            "str", "offset", "proc", "endp", "db", "dw", "dd"
    ));

    public static class FilaCosto {
        public final String instruccion;
        public final String desarrollo;
        public final int costo;
        public final String descripcion;

        public FilaCosto(String instruccion, String desarrollo, int costo, String descripcion) {
            this.instruccion = instruccion;
            this.desarrollo = desarrollo;
            this.costo = costo;
            this.descripcion = descripcion;
        }
    }

    public GeneradorCodigoObjeto(List<GeneradorCodigoIntermedio.Cuadruplo> cuadruplos,
                                 TablaSimbolos tablaSimbolos) {
        this.cuadruplos = cuadruplos;
        this.tablaSimbolos = tablaSimbolos;
    }

    // ════════════════════════════════════════════════════════════════════════
    //  PUNTO DE ENTRADA
    // ════════════════════════════════════════════════════════════════════════

    public void generar() {
        generarCodigoAhoYCostos();
        generarEnsamblador8086();
    }

    // ════════════════════════════════════════════════════════════════════════
    //  PARTE 1: CÓDIGO OBJETO (AHO) Y TABLA DE COSTOS
    // ════════════════════════════════════════════════════════════════════════

    private void agregarCosto(String instr, String desarrollo, int costo, String desc) {
        tablaCostos.add(new FilaCosto(instr, desarrollo, costo, desc));
        costoTotal += costo;
    }

    private void generarCodigoAhoYCostos() {
        String ultimoParam = null;

        for (GeneradorCodigoIntermedio.Cuadruplo q : cuadruplos) {
            switch (q.op) {
                case "=":
                    if (esConstante(q.arg1) || esCadenaLiteral(q.arg1)) {
                        agregarCosto("LD R0, #" + q.arg1, "R0 = " + q.arg1, 2,
                                "Carga el literal " + q.arg1 + " en R0.");
                    } else {
                        agregarCosto("LD R0, " + q.arg1, "R0 = " + q.arg1, 2,
                                "Asigna el valor de memoria (" + q.arg1 + ") a R0.");
                    }
                    agregarCosto("ST " + q.resultado + ", R0", q.resultado + " = R0", 2,
                            "Almacena el contenido de R0 en memoria (" + q.resultado + ").");
                    break;

                case "+":
                case "-":
                case "*":
                case "/":
                    if (q.op.equals("-") && q.arg2 == null) {
                        cargarEnRegistro("R0", q.arg1);
                        agregarCosto("NEG R0", "R0 = -R0", 1, "Niega el signo del valor en R0.");
                        agregarCosto("ST " + q.resultado + ", R0", q.resultado + " = R0", 2,
                                "Almacena resultado en " + q.resultado + ".");
                    } else {
                        String mnem = q.op.equals("+") ? "ADD" :
                                      q.op.equals("-") ? "SUB" :
                                      q.op.equals("*") ? "MUL" : "DIV";
                        cargarEnRegistro("R0", q.arg1);
                        cargarEnRegistro("R1", q.arg2);
                        agregarCosto(mnem + " R0, R0, R1", "R0 = R0 " + q.op + " R1", 1,
                                "Opera R0 y R1 sin acceso adicional a memoria.");
                        agregarCosto("ST " + q.resultado + ", R0", q.resultado + " = R0", 2,
                                "Almacena el resultado en memoria (" + q.resultado + ").");
                    }
                    break;

                case "<":
                case ">":
                case "<=":
                case ">=":
                case "==":
                case "!=":
                    cargarEnRegistro("R0", q.arg1);
                    cargarEnRegistro("R1", q.arg2);
                    agregarCosto("CMP R0, R1", "R0 " + q.op + " R1", 1,
                            "Compara los registros R0 y R1.");
                    agregarCosto("ST " + q.resultado + ", R0", q.resultado + " = cond", 2,
                            "Guarda el resultado booleano en " + q.resultado + ".");
                    break;

                case "&&":
                case "||":
                    String logOp = q.op.equals("&&") ? "AND" : "OR";
                    cargarEnRegistro("R0", q.arg1);
                    cargarEnRegistro("R1", q.arg2);
                    agregarCosto(logOp + " R0, R0, R1", "R0 = R0 " + q.op + " R1", 1,
                            "Operacion logica entre registros.");
                    agregarCosto("ST " + q.resultado + ", R0", q.resultado + " = R0", 2,
                            "Almacena resultado logico en " + q.resultado + ".");
                    break;

                case "!":
                    cargarEnRegistro("R0", q.arg1);
                    agregarCosto("NOT R0", "R0 = !R0", 1, "Niega el valor logico en R0.");
                    agregarCosto("ST " + q.resultado + ", R0", q.resultado + " = R0", 2,
                            "Almacena el resultado en " + q.resultado + ".");
                    break;

                case "label":
                    agregarCosto(q.resultado + ":", "Etiqueta " + q.resultado, 0,
                            "Etiqueta de destino para saltos.");
                    break;

                case "goto":
                    agregarCosto("BR " + q.resultado, "Salto a " + q.resultado, 1,
                            "Salto incondicional a la etiqueta " + q.resultado + ".");
                    break;

                case "if":
                    cargarEnRegistro("R0", q.arg1);
                    agregarCosto("BNEZ R0, " + q.resultado, "Si R0 != 0 -> " + q.resultado, 1,
                            "Salto condicional si la expresion es verdadera.");
                    break;

                case "param":
                    ultimoParam = q.arg1;
                    agregarCosto("PARAM " + q.arg1, "Arg = " + q.arg1, 1,
                            "Prepara parametro para llamada a subrutina.");
                    break;

                case "call":
                    if ("imprimir".equals(q.arg1)) {
                        agregarCosto("CALL imprimir", "Imprimir(" + ultimoParam + ")", 2,
                                "Invoca rutina de salida en pantalla.");
                    } else if ("leer".equals(q.arg1)) {
                        agregarCosto("CALL leer, " + q.resultado, q.resultado + " = entrada", 2,
                                "Invoca rutina de lectura por teclado.");
                    }
                    break;

                default:
                    break;
            }
        }
    }

    private void cargarEnRegistro(String reg, String operando) {
        if (esConstante(operando) || esCadenaLiteral(operando)) {
            agregarCosto("LD " + reg + ", #" + operando, reg + " = " + operando, 2,
                    "Carga el literal " + operando + " en " + reg + ".");
        } else {
            agregarCosto("LD " + reg + ", " + operando, reg + " = " + operando, 2,
                    "Asigna el valor de memoria (" + operando + ") a " + reg + ".");
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  PARTE 2: GENERACIÓN DE ENSAMBLADOR 8086 (MASM 6.11 / EMU8086)
    // ════════════════════════════════════════════════════════════════════════

    private void recolectarDatos() {
        for (GeneradorCodigoIntermedio.Cuadruplo q : cuadruplos) {
            registrarSiEsTemporalOCadena(q.arg1);
            registrarSiEsTemporalOCadena(q.arg2);
            if (!"label".equals(q.op) && !"goto".equals(q.op) && !"if".equals(q.op)) {
                registrarSiEsTemporalOCadena(q.resultado);
            }
        }
    }

    private void registrarSiEsTemporalOCadena(String s) {
        if (s == null || s.isEmpty()) return;
        if (esCadenaLiteral(s)) {
            if (!cadenasLiterales.containsKey(s)) {
                cadenasLiterales.put(s, "str_" + (contadorCadenas++));
            }
        } else if (s.matches("t\\d+")) {
            temporales.add(s);
        }
    }

    private void generarEnsamblador8086() {
        recolectarDatos();

        codigoAsm.append("; ==========================================================\n");
        codigoAsm.append(";  CODIGO OBJETO GENERADO POR COMPILADOR MARTE (8086)\n");
        codigoAsm.append(";  Compatible con MASM 6.11 / DOSBox / EMU8086\n");
        codigoAsm.append("; ==========================================================\n");
        codigoAsm.append("include macros.inc\n\n");

        codigoAsm.append(".model small\n");
        codigoAsm.append(".stack 100h\n\n");

        // ── SEGMENTO DE DATOS ────────────────────────────────────────────────
        codigoAsm.append(".data\n");
        codigoAsm.append("    ; Mensajes del sistema\n");
        codigoAsm.append("    msg_bienvenida db '=== COMPILADOR MARTE - EJECUCION 8086 ===$'\n");
        codigoAsm.append("    msg_subtitulo  db 'Lenguajes y Automatas II - Codigo Objeto$'\n");
        codigoAsm.append("    salto_linea    db 13, 10, '$'\n");
        codigoAsm.append("    prompt_leer    db 'Ingrese valor: $'\n\n");

        codigoAsm.append("    ; Variables del programa\n");
        for (TablaSimbolos.Entrada e : tablaSimbolos.entradas()) {
            codigoAsm.append(String.format("    %-15s dw 0    ; tipo: %s\n",
                    nombreAsm(e.nombre), e.tipo));
        }

        if (!temporales.isEmpty()) {
            codigoAsm.append("\n    ; Variables temporales\n");
            for (String t : temporales) {
                codigoAsm.append(String.format("    %-15s dw 0\n", t));
            }
        }

        if (!cadenasLiterales.isEmpty()) {
            codigoAsm.append("\n    ; Cadenas literales\n");
            for (Map.Entry<String, String> entry : cadenasLiterales.entrySet()) {
                String textoLimpio = entry.getKey().substring(1, entry.getKey().length() - 1)
                        .replace("'", "''");
                codigoAsm.append(String.format("    %-15s db '%s', '$'\n",
                        entry.getValue(), textoLimpio));
            }
        }

        // ── SEGMENTO DE CÓDIGO ───────────────────────────────────────────────
        codigoAsm.append("\n.code\n");
        codigoAsm.append("main proc\n");
        codigoAsm.append("    mov ax, @data\n");
        codigoAsm.append("    mov ds, ax\n\n");

        codigoAsm.append("    ; Presentacion con libreria de macros (marcos y centrado)\n");
        codigoAsm.append("    LIMPIAR_PANTALLA 07h\n");
        codigoAsm.append("    DIBUJAR_MARCO 1, 5, 5, 74, 0Bh\n");
        codigoAsm.append("    IMPRIMIR_CENTRADO msg_bienvenida, 2\n");
        codigoAsm.append("    IMPRIMIR_CENTRADO msg_subtitulo, 4\n");
        codigoAsm.append("    POSICIONAR_CURSOR 7, 0\n\n");

        String ultimoParam = null;

        for (GeneradorCodigoIntermedio.Cuadruplo q : cuadruplos) {
            codigoAsm.append("    ; ").append(q.aTAC()).append("\n");

            switch (q.op) {
                case "=":
                    codigoAsm.append("    mov ax, ").append(operandoAsm(q.arg1)).append("\n");
                    codigoAsm.append("    mov ").append(nombreAsm(q.resultado)).append(", ax\n");
                    break;

                case "+":
                    codigoAsm.append("    mov ax, ").append(operandoAsm(q.arg1)).append("\n");
                    codigoAsm.append("    add ax, ").append(operandoAsm(q.arg2)).append("\n");
                    codigoAsm.append("    mov ").append(nombreAsm(q.resultado)).append(", ax\n");
                    break;

                case "-":
                    if (q.arg2 == null) {
                        codigoAsm.append("    mov ax, ").append(operandoAsm(q.arg1)).append("\n");
                        codigoAsm.append("    neg ax\n");
                        codigoAsm.append("    mov ").append(nombreAsm(q.resultado)).append(", ax\n");
                    } else {
                        codigoAsm.append("    mov ax, ").append(operandoAsm(q.arg1)).append("\n");
                        codigoAsm.append("    sub ax, ").append(operandoAsm(q.arg2)).append("\n");
                        codigoAsm.append("    mov ").append(nombreAsm(q.resultado)).append(", ax\n");
                    }
                    break;

                case "*":
                    codigoAsm.append("    mov ax, ").append(operandoAsm(q.arg1)).append("\n");
                    codigoAsm.append("    mov bx, ").append(operandoAsm(q.arg2)).append("\n");
                    codigoAsm.append("    imul bx\n");
                    codigoAsm.append("    mov ").append(nombreAsm(q.resultado)).append(", ax\n");
                    break;

                case "/":
                    codigoAsm.append("    mov ax, ").append(operandoAsm(q.arg1)).append("\n");
                    codigoAsm.append("    cwd\n");
                    codigoAsm.append("    mov bx, ").append(operandoAsm(q.arg2)).append("\n");
                    codigoAsm.append("    idiv bx\n");
                    codigoAsm.append("    mov ").append(nombreAsm(q.resultado)).append(", ax\n");
                    break;

                case "<":
                case ">":
                case "<=":
                case ">=":
                case "==":
                case "!=":
                    generarComparacion8086(q);
                    break;

                case "&&":
                    codigoAsm.append("    mov ax, ").append(operandoAsm(q.arg1)).append("\n");
                    codigoAsm.append("    and ax, ").append(operandoAsm(q.arg2)).append("\n");
                    codigoAsm.append("    mov ").append(nombreAsm(q.resultado)).append(", ax\n");
                    break;

                case "||":
                    codigoAsm.append("    mov ax, ").append(operandoAsm(q.arg1)).append("\n");
                    codigoAsm.append("    or ax, ").append(operandoAsm(q.arg2)).append("\n");
                    codigoAsm.append("    mov ").append(nombreAsm(q.resultado)).append(", ax\n");
                    break;

                case "!":
                    codigoAsm.append("    mov ax, ").append(operandoAsm(q.arg1)).append("\n");
                    codigoAsm.append("    xor ax, 1\n");
                    codigoAsm.append("    mov ").append(nombreAsm(q.resultado)).append(", ax\n");
                    break;

                case "label":
                    codigoAsm.append(q.resultado).append(":\n");
                    break;

                case "goto":
                    codigoAsm.append("    jmp ").append(q.resultado).append("\n");
                    break;

                case "if":
                    codigoAsm.append("    mov ax, ").append(operandoAsm(q.arg1)).append("\n");
                    codigoAsm.append("    cmp ax, 0\n");
                    codigoAsm.append("    jne ").append(q.resultado).append("\n");
                    break;

                case "param":
                    ultimoParam = q.arg1;
                    break;

                case "call":
                    if ("imprimir".equals(q.arg1) && ultimoParam != null) {
                        TablaSimbolos.Entrada ent = tablaSimbolos.buscar(ultimoParam);
                        boolean esVariableCad = (ent != null && "cad".equals(ent.tipo));

                        if (cadenasLiterales.containsKey(ultimoParam)) {
                            codigoAsm.append("    lea dx, ").append(cadenasLiterales.get(ultimoParam)).append("\n");
                            codigoAsm.append("    mov ah, 09h\n");
                            codigoAsm.append("    int 21h\n");
                        } else if (esVariableCad) {
                            codigoAsm.append("    mov dx, ").append(nombreAsm(ultimoParam)).append("\n");
                            codigoAsm.append("    mov ah, 09h\n");
                            codigoAsm.append("    int 21h\n");
                        } else {
                            codigoAsm.append("    mov ax, ").append(operandoAsm(ultimoParam)).append("\n");
                            codigoAsm.append("    call PRINT_NUM\n");
                        }
                        codigoAsm.append("    call PRINT_NL\n");
                        ultimoParam = null;
                    } else if ("leer".equals(q.arg1)) {
                        codigoAsm.append("    lea dx, prompt_leer\n");
                        codigoAsm.append("    mov ah, 09h\n");
                        codigoAsm.append("    int 21h\n");
                        codigoAsm.append("    call SCAN_NUM\n");
                        codigoAsm.append("    mov ").append(nombreAsm(q.resultado)).append(", ax\n");
                        codigoAsm.append("    call PRINT_NL\n");
                    }
                    break;
            }
            codigoAsm.append("\n");
        }

        // Fin del programa DOS
        codigoAsm.append("    ; Terminar programa\n");
        codigoAsm.append("    mov ah, 4Ch\n");
        codigoAsm.append("    int 21h\n");
        codigoAsm.append("main endp\n\n");

        // Subrutinas auxiliares integradas para que corra directo en MASM / EMU8086
        agregarSubrutinasAuxiliares();

        codigoAsm.append("end main\n");
    }

    private void generarComparacion8086(GeneradorCodigoIntermedio.Cuadruplo q) {
        String etqTrue = "CMP_T" + (contadorEtiquetasAsm++);
        String etqFin = "CMP_F" + (contadorEtiquetasAsm++);

        String salto;
        switch (q.op) {
            case "<":  salto = "jl";  break;
            case ">":  salto = "jg";  break;
            case "<=": salto = "jle"; break;
            case ">=": salto = "jge"; break;
            case "==": salto = "je";  break;
            default:   salto = "jne"; break;
        }

        codigoAsm.append("    mov ax, ").append(operandoAsm(q.arg1)).append("\n");
        codigoAsm.append("    cmp ax, ").append(operandoAsm(q.arg2)).append("\n");
        codigoAsm.append("    ").append(salto).append(" ").append(etqTrue).append("\n");
        codigoAsm.append("    mov ").append(nombreAsm(q.resultado)).append(", 0\n");
        codigoAsm.append("    jmp ").append(etqFin).append("\n");
        codigoAsm.append(etqTrue).append(":\n");
        codigoAsm.append("    mov ").append(nombreAsm(q.resultado)).append(", 1\n");
        codigoAsm.append(etqFin).append(":\n");
    }

    private void agregarSubrutinasAuxiliares() {
        codigoAsm.append("; ==========================================================\n");
        codigoAsm.append(";  SUBRUTINAS AUXILIARES DE E/S PARA 8086\n");
        codigoAsm.append("; ==========================================================\n\n");

        // PRINT_NL
        codigoAsm.append("PRINT_NL proc\n");
        codigoAsm.append("    push ax\n");
        codigoAsm.append("    push dx\n");
        codigoAsm.append("    lea dx, salto_linea\n");
        codigoAsm.append("    mov ah, 09h\n");
        codigoAsm.append("    int 21h\n");
        codigoAsm.append("    pop dx\n");
        codigoAsm.append("    pop ax\n");
        codigoAsm.append("    ret\n");
        codigoAsm.append("PRINT_NL endp\n\n");

        // PRINT_NUM (imprime entero con signo en AX)
        codigoAsm.append("PRINT_NUM proc\n");
        codigoAsm.append("    push ax\n");
        codigoAsm.append("    push bx\n");
        codigoAsm.append("    push cx\n");
        codigoAsm.append("    push dx\n");
        codigoAsm.append("    cmp ax, 0\n");
        codigoAsm.append("    jge pn_pos\n");
        codigoAsm.append("    push ax\n");
        codigoAsm.append("    mov dl, '-'\n");
        codigoAsm.append("    mov ah, 02h\n");
        codigoAsm.append("    int 21h\n");
        codigoAsm.append("    pop ax\n");
        codigoAsm.append("    neg ax\n");
        codigoAsm.append("pn_pos:\n");
        codigoAsm.append("    mov cx, 0\n");
        codigoAsm.append("    mov bx, 10\n");
        codigoAsm.append("pn_loop:\n");
        codigoAsm.append("    xor dx, dx\n");
        codigoAsm.append("    div bx\n");
        codigoAsm.append("    push dx\n");
        codigoAsm.append("    inc cx\n");
        codigoAsm.append("    cmp ax, 0\n");
        codigoAsm.append("    jne pn_loop\n");
        codigoAsm.append("pn_print:\n");
        codigoAsm.append("    pop dx\n");
        codigoAsm.append("    add dl, '0'\n");
        codigoAsm.append("    mov ah, 02h\n");
        codigoAsm.append("    int 21h\n");
        codigoAsm.append("    loop pn_print\n");
        codigoAsm.append("    pop dx\n");
        codigoAsm.append("    pop cx\n");
        codigoAsm.append("    pop bx\n");
        codigoAsm.append("    pop ax\n");
        codigoAsm.append("    ret\n");
        codigoAsm.append("PRINT_NUM endp\n\n");

        // SCAN_NUM (lee entero con signo desde teclado y lo deja en AX)
        codigoAsm.append("SCAN_NUM proc\n");
        codigoAsm.append("    push bx\n");
        codigoAsm.append("    push cx\n");
        codigoAsm.append("    push dx\n");
        codigoAsm.append("    xor bx, bx\n");
        codigoAsm.append("    xor cx, cx\n");
        codigoAsm.append("sn_read:\n");
        codigoAsm.append("    mov ah, 01h\n");
        codigoAsm.append("    int 21h\n");
        codigoAsm.append("    cmp al, 13\n");
        codigoAsm.append("    je sn_done\n");
        codigoAsm.append("    cmp al, '-'\n");
        codigoAsm.append("    jne sn_digit\n");
        codigoAsm.append("    mov cx, 1\n");
        codigoAsm.append("    jmp sn_read\n");
        codigoAsm.append("sn_digit:\n");
        codigoAsm.append("    sub al, '0'\n");
        codigoAsm.append("    mov ah, 0\n");
        codigoAsm.append("    push ax\n");
        codigoAsm.append("    mov ax, bx\n");
        codigoAsm.append("    mov dx, 10\n");
        codigoAsm.append("    mul dx\n");
        codigoAsm.append("    pop dx\n");
        codigoAsm.append("    add ax, dx\n");
        codigoAsm.append("    mov bx, ax\n");
        codigoAsm.append("    jmp sn_read\n");
        codigoAsm.append("sn_done:\n");
        codigoAsm.append("    mov ax, bx\n");
        codigoAsm.append("    cmp cx, 1\n");
        codigoAsm.append("    jne sn_ret\n");
        codigoAsm.append("    neg ax\n");
        codigoAsm.append("sn_ret:\n");
        codigoAsm.append("    pop dx\n");
        codigoAsm.append("    pop cx\n");
        codigoAsm.append("    pop bx\n");
        codigoAsm.append("    ret\n");
        codigoAsm.append("SCAN_NUM endp\n\n");
    }

    // ════════════════════════════════════════════════════════════════════════
    //  UTILIDADES Y SALIDAS
    // ════════════════════════════════════════════════════════════════════════

    private boolean esCadenaLiteral(String s) {
        return s != null && s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"");
    }

    private boolean esConstante(String s) {
        if (s == null) return false;
        if (s.equals("true") || s.equals("false") || s.equals("verdadero") || s.equals("falso")) return true;
        return s.matches("-?\\d+(\\.\\d+)?");
    }

    private String operandoAsm(String s) {
        if (s == null) return "0";
        if (cadenasLiterales.containsKey(s)) {
            return "offset " + cadenasLiterales.get(s);
        }
        if (s.equals("true") || s.equals("verdadero")) return "1";
        if (s.equals("false") || s.equals("falso")) return "0";
        if (s.matches("-?\\d+(\\.\\d+)?")) {
            long val = (long) Double.parseDouble(s);
            if (val > 32767) val = 32767;
            if (val < -32768) val = -32768;
            return String.valueOf(val);
        }
        return nombreAsm(s);
    }

    private String nombreAsm(String id) {
        if (RESERVADAS_8086.contains(id.toLowerCase())) {
            return "v_" + id;
        }
        return id;
    }

    public void imprimirResultados() {
        System.out.println("\n╔══════════════════════════════════════════════════════════════════════════════════════╗");
        System.out.println("║                    CÓDIGO OBJETO (AHO) Y TABLA DE COSTOS                             ║");
        System.out.println("╠══════════════════════════════════════════════════════════════════════════════════════╣");
        System.out.printf("  %-18s | %-18s | %-5s | %s%n",
                "INSTRUCCION", "DESARROLLO", "COSTO", "DESCRIPCION");
        System.out.println("  " + "─".repeat(84));
        for (FilaCosto f : tablaCostos) {
            System.out.printf("  %-18s | %-18s | %-5d | %s%n",
                    f.instruccion, f.desarrollo, f.costo, f.descripcion);
        }
        System.out.println("  " + "─".repeat(84));
        System.out.printf("  %-39s | %-5d |%n", "COSTO TOTAL", costoTotal);
        System.out.println("╚══════════════════════════════════════════════════════════════════════════════════════╝");
    }

    public void guardarArchivoAsm(String rutaArchivo) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(rutaArchivo))) {
            out.print(codigoAsm.toString());
        }
    }

    public void guardarArchivoCostos(String rutaArchivo) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(rutaArchivo))) {
            out.println("========================================================================================");
            out.println("                    CÓDIGO OBJETO (AHO) Y TABLA DE COSTOS");
            out.println("========================================================================================");
            out.printf("  %-18s | %-18s | %-5s | %s%n",
                    "INSTRUCCION", "DESARROLLO", "COSTO", "DESCRIPCION");
            out.println("  " + "-".repeat(84));
            for (FilaCosto f : tablaCostos) {
                out.printf("  %-18s | %-18s | %-5d | %s%n",
                        f.instruccion, f.desarrollo, f.costo, f.descripcion);
            }
            out.println("  " + "-".repeat(84));
            out.printf("  %-39s | %-5d |%n", "COSTO TOTAL", costoTotal);
            out.println("========================================================================================");
        }
    }

    public String getCodigoAsm() {
        return codigoAsm.toString();
    }
}