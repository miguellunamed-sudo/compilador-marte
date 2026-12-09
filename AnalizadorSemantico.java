import java.util.Stack;
import java.util.List;
import java.util.ArrayList;

/**
 * AnalizadorSemantico.java
 * Recorre el AST generado por el Parser, utilizando una pila semántica
 * para validar la compatibilidad de tipos y las reglas de alcance.
 */
public class AnalizadorSemantico {

    private final NodoAST.Programa raiz;
    private final TablaSimbolos tablaSimbolos;

    // Pila Semántica LIFO
    private final Stack<String> pilaSemantica;
    private final List<String> erroresSemanticos;
    private final StringBuilder bitacora = new StringBuilder();

    public AnalizadorSemantico(NodoAST.Programa raiz, TablaSimbolos tablaSimbolos) {
        this.raiz = raiz;
        this.tablaSimbolos = tablaSimbolos;
        this.pilaSemantica = new Stack<>();
        this.erroresSemanticos = new ArrayList<>();
    }

    public void analizar() {
        log("  [INICIO] Iniciando recorrido del AST para validación semántica...\n");
        visitarBloque(raiz.instrucciones);
        log("\n  [FIN] Recorrido semántico finalizado.");
    }

    public boolean hayErrores() {
        return !erroresSemanticos.isEmpty();
    }

    public void imprimirErrores() {
        for (String error : erroresSemanticos) {
            System.err.println("  " + error);
        }
    }

    private void pushPila(String tipo) {
        pilaSemantica.push(tipo);
        log("    └─> [PILA] PUSH: '" + tipo + "'  |  Estado actual: " + pilaSemantica);
    }

    private String popPila() {
        if (pilaSemantica.isEmpty()) {
            return "error";
        }
        String tipo = pilaSemantica.pop();
        log("    └─> [PILA] POP:  '" + tipo + "'  |  Estado actual: " + pilaSemantica);
        return tipo;
    }

    // ════════════════════════════════════════════════════════════════════════
    // ENRUTADOR PRINCIPAL
    // ════════════════════════════════════════════════════════════════════════

    private void visitar(NodoAST nodo) {
        if (nodo == null)
            return;

        if (nodo instanceof NodoAST.BloqueInstrucciones) {
            visitarBloque((NodoAST.BloqueInstrucciones) nodo);
        } else if (nodo instanceof NodoAST.Asignacion) {
            visitarAsignacion((NodoAST.Asignacion) nodo);
        } else if (nodo instanceof NodoAST.ExpBinaria) {
            visitarExpBinaria((NodoAST.ExpBinaria) nodo);
        } else if (nodo instanceof NodoAST.ExpUnaria) {
            visitarExpUnaria((NodoAST.ExpUnaria) nodo);
        } else if (nodo instanceof NodoAST.Si) {
            visitarSi((NodoAST.Si) nodo);
        } else if (nodo instanceof NodoAST.Mientras) {
            visitarMientras((NodoAST.Mientras) nodo);
        } else if (nodo instanceof NodoAST.Para) {
            visitarPara((NodoAST.Para) nodo);
        } else if (nodo instanceof NodoAST.Imprimir) {
            visitarImprimir((NodoAST.Imprimir) nodo);
        } else if (nodo instanceof NodoAST.Leer) {
            visitarLeer((NodoAST.Leer) nodo);
        } else if (nodo instanceof NodoAST.Retornar) {
            visitarRetornar((NodoAST.Retornar) nodo);
        } else if (nodo instanceof NodoAST.Identificador) {
            visitarIdentificador((NodoAST.Identificador) nodo);
        } else if (nodo instanceof NodoAST.Numero) {
            visitarNumero((NodoAST.Numero) nodo);
        } else if (nodo instanceof NodoAST.Cadena) {
            log("  • Cargar Literal Cadena en línea " + nodo.linea);
            pushPila("cad");
        } else if (nodo instanceof NodoAST.Booleano) {
            log("  • Cargar Literal Booleano en línea " + nodo.linea);
            pushPila("bool");
        } else if (nodo instanceof NodoAST.Nulo) {
            log("  • Cargar Literal Nulo en línea " + nodo.linea);
            pushPila("nulo");
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // MÉTODOS DE VISITA (SENTENCIAS Y ESTRUCTURAS DE CONTROL)
    // ════════════════════════════════════════════════════════════════════════

    private void visitarBloque(NodoAST.BloqueInstrucciones bloque) {
        for (NodoAST sentencia : bloque.sentencias) {
            visitar(sentencia);
        }
    }

    private void visitarSi(NodoAST.Si nodo) {
        log("  • Evaluando Estructura SI (Línea " + nodo.linea + ")");
        visitar(nodo.condicion);
        String tipoCondicion = popPila();

        if (!tipoCondicion.equals("bool") && !tipoCondicion.equals("error")) {
            registrarError(nodo.linea, "La condición del 'si' debe ser booleana. Se encontró: " + tipoCondicion);
        } else {
            log("    └─> [OK] Condición de 'si' es de tipo válida ('bool')");
        }

        visitar(nodo.bloqueSi);
        if (nodo.bloqueSino != null)
            visitar(nodo.bloqueSino);
    }

    private void visitarMientras(NodoAST.Mientras nodo) {
        log("  • Evaluando Bucle MIENTRAS (Línea " + nodo.linea + ")");
        visitar(nodo.condicion);
        String tipoCondicion = popPila();

        if (!tipoCondicion.equals("bool") && !tipoCondicion.equals("error")) {
            registrarError(nodo.linea, "La condición del 'mientras' debe ser booleana. Se encontró: " + tipoCondicion);
        } else {
            log("    └─> [OK] Condición del 'mientras' es de tipo válida ('bool')");
        }

        visitar(nodo.cuerpo);
    }

    private void visitarPara(NodoAST.Para nodo) {
        log("  • Evaluando Bucle PARA (Línea " + nodo.linea + ")");
        visitar(nodo.inicializacion);

        visitar(nodo.condicion);
        String tipoCondicion = popPila();
        if (!tipoCondicion.equals("bool") && !tipoCondicion.equals("error")) {
            registrarError(nodo.linea, "La condición del 'para' debe ser booleana. Se encontró: " + tipoCondicion);
        } else {
            log("    └─> [OK] Condición del 'para' es válida ('bool')");
        }

        visitar(nodo.incremento);
        visitar(nodo.cuerpo);
    }

    private void visitarImprimir(NodoAST.Imprimir nodo) {
        log("  • Evaluando Sentencia IMPRIMIR (Línea " + nodo.linea + ")");
        visitar(nodo.argumento);
        popPila();
    }

    private void visitarLeer(NodoAST.Leer nodo) {
        log("  • Evaluando Sentencia LEER en var '" + nodo.nombre + "' (Línea " + nodo.linea + ")");
        if (!tablaSimbolos.estaDeclarado(nodo.nombre)) {
            registrarError(nodo.linea,
                    "La variable '" + nodo.nombre + "' en la instrucción 'leer' no ha sido declarada.");
        } else {
            log("    └─> [OK] Variable '" + nodo.nombre + "' declarada correctamente.");
        }
    }

    private void visitarRetornar(NodoAST.Retornar nodo) {
        log("  • Evaluando Sentencia RETORNAR (Línea " + nodo.linea + ")");
        visitar(nodo.valor);
        popPila();
    }

    private void visitarAsignacion(NodoAST.Asignacion nodo) {
        log("  • Evaluando ASIGNACIÓN a '" + nodo.nombre + "' (Línea " + nodo.linea + ")");
        if (!tablaSimbolos.estaDeclarado(nodo.nombre)) {
            registrarError(nodo.linea,
                    "No se puede asignar a la variable '" + nodo.nombre + "' porque no está declarada.");
            return;
        }

        visitar(nodo.valor);
        String tipoExpresion = popPila();
        String tipoVariable = tablaSimbolos.buscar(nodo.nombre).tipo;

        if (!tipoExpresion.equals("error") && !tiposSonCompatibles(tipoVariable, tipoExpresion)) {
            registrarError(nodo.linea, "Error de asignación: No se puede asignar '" + tipoExpresion
                    + "' a la variable '" + nodo.nombre + "' de tipo '" + tipoVariable + "'.");
        } else {
            log("    └─> [OK] Asignación válida: '" + tipoExpresion + "' es compatible con '"
                    + nodo.nombre + "' (" + tipoVariable + ")");
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // MÉTODOS DE VISITA (EXPRESIONES Y OPERADORES)
    // ════════════════════════════════════════════════════════════════════════

    private void visitarExpBinaria(NodoAST.ExpBinaria nodo) {
        log("  • Evaluando Expresión Binaria con Op '" + nodo.operador + "' (Línea " + nodo.linea + ")");
        visitar(nodo.izquierda);
        visitar(nodo.derecha);

        String tipoDer = popPila();
        String tipoIzq = popPila();

        if (tipoIzq.equals("error") || tipoDer.equals("error")) {
            pushPila("error");
            return;
        }

        if (esOperadorAritmetico(nodo.operador)) {
            if ((tipoIzq.equals("entero") || tipoIzq.equals("flotante")) &&
                    (tipoDer.equals("entero") || tipoDer.equals("flotante"))) {

                String tipoRes = (tipoIzq.equals("flotante") || tipoDer.equals("flotante")) ? "flotante" : "entero";
                log("    └─> Operación Aritmética: " + tipoIzq + " " + nodo.operador + " " + tipoDer
                        + " => " + tipoRes);
                pushPila(tipoRes);
            } else {
                registrarError(nodo.linea, "Tipos incompatibles para operador aritmético '" + nodo.operador + "'. ('"
                        + tipoIzq + "' y '" + tipoDer + "')");
                pushPila("error");
            }
        } else if (esOperadorRelacional(nodo.operador)) {
            boolean sonNumeros = (tipoIzq.equals("entero") || tipoIzq.equals("flotante")) &&
                    (tipoDer.equals("entero") || tipoDer.equals("flotante"));
            boolean sonIguales = tipoIzq.equals(tipoDer);

            if (sonNumeros || sonIguales) {
                log("    └─> Operación Relacional: " + tipoIzq + " " + nodo.operador + " " + tipoDer + " => bool");
                pushPila("bool");
            } else {
                registrarError(nodo.linea, "Tipos incompatibles para operador relacional '" + nodo.operador + "'. ('"
                        + tipoIzq + "' y '" + tipoDer + "')");
                pushPila("error");
            }
        } else if (esOperadorLogico(nodo.operador)) {
            if (tipoIzq.equals("bool") && tipoDer.equals("bool")) {
                log("    └─> Operación Lógica: " + tipoIzq + " " + nodo.operador + " " + tipoDer + " => bool");
                pushPila("bool");
            } else {
                registrarError(nodo.linea, "Los operadores lógicos ('" + nodo.operador
                        + "') requieren tipos booleanos. Se encontraron ('" + tipoIzq + "' y '" + tipoDer + "')");
                pushPila("error");
            }
        } else {
            pushPila("error");
        }
    }

    private void visitarExpUnaria(NodoAST.ExpUnaria nodo) {
        log("  • Evaluando Expresión Unaria con Op '" + nodo.operador + "' (Línea " + nodo.linea + ")");
        visitar(nodo.operando);
        String tipoOp = popPila();

        if (tipoOp.equals("error")) {
            pushPila("error");
            return;
        }

        if (nodo.operador.equals("!")) {
            if (tipoOp.equals("bool")) {
                log("    └─> Operación Unaria: !" + tipoOp + " => bool");
                pushPila("bool");
            } else {
                registrarError(nodo.linea, "El operador unario '!' requiere un booleano. Se encontró: " + tipoOp);
                pushPila("error");
            }
        } else if (nodo.operador.equals("-")) {
            if (tipoOp.equals("entero") || tipoOp.equals("flotante")) {
                log("    └─> Operación Unaria: -" + tipoOp + " => " + tipoOp);
                pushPila(tipoOp);
            } else {
                registrarError(nodo.linea, "El operador unario '-' requiere un tipo numérico. Se encontró: " + tipoOp);
                pushPila("error");
            }
        } else {
            registrarError(nodo.linea, "Operador unario desconocido: " + nodo.operador);
            pushPila("error");
        }
    }

    private void visitarIdentificador(NodoAST.Identificador nodo) {
        log("  • Buscando Identificador '" + nodo.nombre + "' en Tabla de Símbolos (Línea " + nodo.linea + ")");
        if (!tablaSimbolos.estaDeclarado(nodo.nombre)) {
            registrarError(nodo.linea, "Variable '" + nodo.nombre + "' usada en una expresión no ha sido declarada.");
            pushPila("error");
            return;
        }
        TablaSimbolos.Entrada entrada = tablaSimbolos.buscar(nodo.nombre);
        log("    └─> Encontrado: ID '" + nodo.nombre + "' tiene tipo '" + entrada.tipo + "'");
        pushPila(entrada.tipo);
    }

    private void visitarNumero(NodoAST.Numero nodo) {
        String tipoNum = (nodo.valor == Math.floor(nodo.valor) && !Double.isInfinite(nodo.valor)) ? "entero"
                : "flotante";
        log("  • Cargar Literal Numérico (" + nodo.valor + ") en línea " + nodo.linea);
        pushPila(tipoNum);
    }

    // ════════════════════════════════════════════════════════════════════════
    // UTILIDADES AUXILIARES
    // ════════════════════════════════════════════════════════════════════════

    private void registrarError(int linea, String mensaje) {
        erroresSemanticos.add("Error semántico | Línea " + linea + " | " + mensaje);
        log("    └─> [ERROR] Línea " + linea + ": " + mensaje);
    }

    private boolean esOperadorAritmetico(String op) {
        return op.equals("+") || op.equals("-") || op.equals("*") || op.equals("/");
    }

    private boolean esOperadorRelacional(String op) {
        return op.equals(">") || op.equals("<") || op.equals("==") || op.equals("!=") || op.equals(">=")
                || op.equals("<=");
    }

    private boolean esOperadorLogico(String op) {
        return op.equals("&&") || op.equals("||");
    }

    private boolean tiposSonCompatibles(String tipoVar, String tipoExp) {
        if (tipoVar.equals(tipoExp))
            return true;
        if (tipoVar.equals("flotante") && tipoExp.equals("entero"))
            return true;
        return false;
    }

    private void log(String msg) {
        System.out.println(msg);
        bitacora.append(msg).append("\n");
    }

    public void guardarArchivoSem(String rutaArchivo) throws java.io.IOException {
        try (java.io.PrintWriter out = new java.io.PrintWriter(new java.io.FileWriter(rutaArchivo))) {
            out.println("============================================================");
            out.println("          REPORTE DE ANALISIS SEMANTICO (PILA LIFO)");
            out.println("============================================================");
            out.print(bitacora.toString());
            out.println("\n============================================================");
            if (hayErrores()) {
                out.println("RESULTADO: SE ENCONTRARON ERRORES SEMANTICOS");
                for (String err : erroresSemanticos) {
                    out.println("  " + err);
                }
            } else {
                out.println("RESULTADO: ANALISIS SEMANTICO COMPLETADO SIN ERRORES");
            }
            out.println("============================================================");
        }
    }
}