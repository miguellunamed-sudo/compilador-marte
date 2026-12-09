import java.util.*;

/**
 * OptimizadorCodigo.java
 * ──────────────────────────────────────────────────────────────────────────────
 * Implementa las optimizaciones de código intermedio (Cuádruplos / TAC):
 *   • 3.1.1 Locales   : Plegado de constantes, simplificación algebraica,
 *                       propagación de constantes/copias y subexpresiones comunes
 *                       (incluyendo operadores unarios y conmutativos: y+z == z+y).
 *   • 3.1.2 Ciclos    : Extracción de código invariante de ciclo (LICM).
 *   • 3.1.3 Globales  : Eliminación de código muerto e inalcanzable.
 *   • 3.1.4 Mirilla   : Fusión de temporales de un solo uso, simplificación de
 *                       saltos, etiquetas huérfanas y autocopias.
 *   • 3.2.1 Costos    : Reporte comparativo de instrucciones, temporales y costo.
 * ──────────────────────────────────────────────────────────────────────────────
 */
public class OptimizadorCodigo {

    private final List<GeneradorCodigoIntermedio.Cuadruplo> originales;
    private List<GeneradorCodigoIntermedio.Cuadruplo> optimizados;
    private final List<String> bitacora = new ArrayList<>();

    public OptimizadorCodigo(List<GeneradorCodigoIntermedio.Cuadruplo> cuadruplos) {
        this.originales = new ArrayList<>();
        this.optimizados = new ArrayList<>();
        for (GeneradorCodigoIntermedio.Cuadruplo q : cuadruplos) {
            this.originales.add(q.copiar());
            this.optimizados.add(q.copiar());
        }
    }

    public List<GeneradorCodigoIntermedio.Cuadruplo> getOptimizados() {
        return optimizados;
    }

    /**
     * Ejecuta las pasadas de optimización hasta alcanzar un punto fijo.
     */
    public void optimizar() {
        boolean huboCambio = true;
        int pasada = 0;

        while (huboCambio && pasada < 20) {
            huboCambio = false;
            pasada++;

            if (plegadoYSimplificacionAlgebraica()) huboCambio = true; // 3.1.1 Local
            if (subexpresionesComunesLocales())     huboCambio = true; // 3.1.1 Local
            if (propagacionConstantesYCopias())     huboCambio = true; // 3.1.1 Local
            if (extraccionInvariantesDeCiclo())     huboCambio = true; // 3.1.2 Ciclos
            if (optimizacionDeMirilla())            huboCambio = true; // 3.1.4 Mirilla
            if (eliminacionCodigoInalcanzable())    huboCambio = true; // 3.1.3 Global
            if (eliminacionCodigoMuerto())          huboCambio = true; // 3.1.3 Global
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  3.1.1 OPTIMIZACIONES LOCALES
    // ════════════════════════════════════════════════════════════════════════

    private boolean plegadoYSimplificacionAlgebraica() {
        boolean cambio = false;

        for (GeneradorCodigoIntermedio.Cuadruplo q : optimizados) {
            if (esOperadorBinario(q.op) && q.arg2 != null) {
                // 1) Plegado de constantes numéricas
                if (esNumero(q.arg1) && esNumero(q.arg2)) {
                    double a = Double.parseDouble(q.arg1);
                    double b = Double.parseDouble(q.arg2);
                    String valor = evaluarNumerica(q.op, a, b);
                    if (valor != null) {
                        bitacora.add("[3.1.1 Local - Plegado] " + q.aTAC() + "  ==>  " + q.resultado + " = " + valor);
                        q.op = "=";
                        q.arg1 = valor;
                        q.arg2 = null;
                        cambio = true;
                        continue;
                    }
                }

                // 2) Plegado de constantes booleanas
                if (esBooleano(q.arg1) && esBooleano(q.arg2)) {
                    boolean a = Boolean.parseBoolean(q.arg1);
                    boolean b = Boolean.parseBoolean(q.arg2);
                    String valor = evaluarBooleana(q.op, a, b);
                    if (valor != null) {
                        bitacora.add("[3.1.1 Local - Plegado] " + q.aTAC() + "  ==>  " + q.resultado + " = " + valor);
                        q.op = "=";
                        q.arg1 = valor;
                        q.arg2 = null;
                        cambio = true;
                        continue;
                    }
                }

                // 3) Simplificación algebraica / Reducción de potencia
                String antes = q.aTAC();
                boolean simplificado = false;
                if (q.op.equals("+") && esCero(q.arg2)) {
                    q.op = "="; q.arg2 = null; simplificado = true;
                } else if (q.op.equals("+") && esCero(q.arg1)) {
                    q.op = "="; q.arg1 = q.arg2; q.arg2 = null; simplificado = true;
                } else if (q.op.equals("-") && esCero(q.arg2)) {
                    q.op = "="; q.arg2 = null; simplificado = true;
                } else if (q.op.equals("*") && esUno(q.arg2)) {
                    q.op = "="; q.arg2 = null; simplificado = true;
                } else if (q.op.equals("*") && esUno(q.arg1)) {
                    q.op = "="; q.arg1 = q.arg2; q.arg2 = null; simplificado = true;
                } else if (q.op.equals("*") && (esCero(q.arg1) || esCero(q.arg2))) {
                    q.op = "="; q.arg1 = "0"; q.arg2 = null; simplificado = true;
                } else if (q.op.equals("/") && esUno(q.arg2)) {
                    q.op = "="; q.arg2 = null; simplificado = true;
                } else if (q.op.equals("*") && esDos(q.arg2)) {
                    q.op = "+"; q.arg2 = q.arg1; simplificado = true;
                } else if (q.op.equals("*") && esDos(q.arg1)) {
                    q.op = "+"; q.arg1 = q.arg2; simplificado = true;
                }

                if (simplificado) {
                    bitacora.add("[3.1.1 Local - Simplificación] " + antes + "  ==>  " + q.aTAC());
                    cambio = true;
                }
            } else if (q.op.equals("!") && esBooleano(q.arg1)) {
                String res = String.valueOf(!Boolean.parseBoolean(q.arg1));
                bitacora.add("[3.1.1 Local - Plegado] " + q.aTAC() + "  ==>  " + q.resultado + " = " + res);
                q.op = "=";
                q.arg1 = res;
                q.arg2 = null;
                cambio = true;
            } else if (q.op.equals("-") && q.arg2 == null && esNumero(q.arg1)) {
                double val = -Double.parseDouble(q.arg1);
                String res = formatearNumero(val);
                bitacora.add("[3.1.1 Local - Plegado] " + q.aTAC() + "  ==>  " + q.resultado + " = " + res);
                q.op = "=";
                q.arg1 = res;
                cambio = true;
            }
        }
        return cambio;
    }

    /**
     * Eliminación de subexpresiones comunes dentro de cada bloque básico.
     * Soporta operadores unarios (-c, !x) y conmutativos (y + z == z + y, a * b == b * a).
     */
    private boolean subexpresionesComunesLocales() {
        boolean cambio = false;
        Map<String, String> expresiones = new HashMap<>();

        for (GeneradorCodigoIntermedio.Cuadruplo q : optimizados) {
            if (q.op.equals("label") || q.op.equals("goto") || q.op.equals("if")) {
                expresiones.clear();
                continue;
            }

            String clave = null;
            if (q.arg2 == null && esOperadorUnario(q.op)) {
                clave = "UNARIO|" + q.op + "|" + q.arg1;
            } else if (q.arg2 != null && esOperadorBinario(q.op)) {
                String a1 = q.arg1;
                String a2 = q.arg2;
                // Normalizar orden para operadores conmutativos (+, *, ==, !=, &&, ||)
                if (esConmutativo(q.op) && a1 != null && a2 != null && a1.compareTo(a2) > 0) {
                    String aux = a1;
                    a1 = a2;
                    a2 = aux;
                }
                clave = q.op + "|" + a1 + "|" + a2;
            }

            // 1) Buscar si esta subexpresión ya fue calculada antes
            boolean reutilizada = false;
            if (clave != null && expresiones.containsKey(clave)) {
                String tempPrevio = expresiones.get(clave);
                String antes = q.aTAC();
                q.op = "=";
                q.arg1 = tempPrevio;
                q.arg2 = null;
                bitacora.add("[3.1.1 Local - Subexpresión común] " + antes + "  ==>  " + q.aTAC());
                cambio = true;
                reutilizada = true;
            }

            // 2) Invalidar expresiones que dependan de la variable que se está modificando
            if (q.resultado != null && !q.op.equals("call")) {
                String mod = q.resultado;
                expresiones.entrySet().removeIf(e -> {
                    String[] p = e.getKey().split("\\|");
                    if (p[0].equals("UNARIO")) {
                        return p[2].equals(mod) || e.getValue().equals(mod);
                    }
                    return p[1].equals(mod) || p[2].equals(mod) || e.getValue().equals(mod);
                });
            }

            // 3) Registrar la nueva expresión (solo si no se reutilizó y el destino no es operando)
            if (!reutilizada && clave != null && q.resultado != null) {
                boolean seAutoModifica = q.resultado.equals(q.arg1) || q.resultado.equals(q.arg2);
                if (!seAutoModifica) {
                    expresiones.put(clave, q.resultado);
                }
            }
        }
        return cambio;
    }

    private boolean propagacionConstantesYCopias() {
        boolean cambio = false;
        Map<String, String> copias = new HashMap<>();

        for (GeneradorCodigoIntermedio.Cuadruplo q : optimizados) {
            if (q.op.equals("label") || q.op.equals("goto")) {
                copias.clear();
                continue;
            }

            if (q.arg1 != null && !q.op.equals("call") && copias.containsKey(q.arg1)) {
                String viejo = q.arg1;
                String nuevo = copias.get(viejo);
                if (!viejo.equals(nuevo)) {
                    String antes = q.aTAC();
                    q.arg1 = nuevo;
                    bitacora.add("[3.1.1 Local - Propagación] " + antes + "  ==>  " + q.aTAC());
                    cambio = true;
                }
            }

            if (q.arg2 != null && !q.op.equals("call") && copias.containsKey(q.arg2)) {
                String viejo = q.arg2;
                String nuevo = copias.get(viejo);
                if (!viejo.equals(nuevo)) {
                    String antes = q.aTAC();
                    q.arg2 = nuevo;
                    bitacora.add("[3.1.1 Local - Propagación] " + antes + "  ==>  " + q.aTAC());
                    cambio = true;
                }
            }

            if (q.op.equals("if")) {
                copias.clear();
                continue;
            }

            if (q.resultado != null && !q.op.equals("label") && !q.op.equals("goto") && !q.op.equals("if")) {
                String dest = q.resultado;
                copias.remove(dest);
                copias.entrySet().removeIf(e -> e.getValue().equals(dest));

                // Propagamos: constantes, copias entre temporales (t3 = t1), o copias entre variables
                // (evitamos sustituir una variable de usuario por un temporal, ej. a = t5)
                if (q.op.equals("=") && q.arg1 != null && !dest.equals(q.arg1)) {
                    if (esConstante(q.arg1) || esTemporal(dest) || !esTemporal(q.arg1)) {
                        copias.put(dest, q.arg1);
                    }
                }
            }
        }
        return cambio;
    }

    // ════════════════════════════════════════════════════════════════════════
    //  3.1.2 OPTIMIZACIÓN DE CICLOS
    // ════════════════════════════════════════════════════════════════════════

    private boolean extraccionInvariantesDeCiclo() {
        boolean cambio = false;

        Map<String, Integer> posEtiquetas = new HashMap<>();
        for (int i = 0; i < optimizados.size(); i++) {
            if (optimizados.get(i).op.equals("label")) {
                posEtiquetas.put(optimizados.get(i).resultado, i);
            }
        }

        for (int fin = 0; fin < optimizados.size(); fin++) {
            GeneradorCodigoIntermedio.Cuadruplo qFin = optimizados.get(fin);
            if (qFin.op.equals("goto") && posEtiquetas.containsKey(qFin.resultado)) {
                int inicio = posEtiquetas.get(qFin.resultado);
                if (inicio < fin) {
                    Map<String, Integer> escrituras = new HashMap<>();
                    for (int k = inicio + 1; k < fin; k++) {
                        GeneradorCodigoIntermedio.Cuadruplo inst = optimizados.get(k);
                        if (inst.resultado != null && !inst.op.equals("label")
                                && !inst.op.equals("goto") && !inst.op.equals("if")) {
                            escrituras.merge(inst.resultado, 1, Integer::sum);
                        }
                    }

                    int inicioCuerpo = inicio + 1;
                    for (int k = inicio + 1; k < fin; k++) {
                        if (optimizados.get(k).op.equals("label")) {
                            inicioCuerpo = k + 1;
                            break;
                        }
                    }

                    for (int k = inicioCuerpo; k < fin; k++) {
                        GeneradorCodigoIntermedio.Cuadruplo inst = optimizados.get(k);
                        if (esOperadorBinario(inst.op) && inst.arg2 != null && !esRelacionalOLogico(inst.op)) {
                            boolean arg1Invariante = !escrituras.containsKey(inst.arg1);
                            boolean arg2Invariante = !escrituras.containsKey(inst.arg2);
                            boolean destinoUnico   = escrituras.getOrDefault(inst.resultado, 0) == 1;

                            if (arg1Invariante && arg2Invariante && destinoUnico) {
                                GeneradorCodigoIntermedio.Cuadruplo movida = optimizados.remove(k);
                                optimizados.add(inicio, movida);
                                bitacora.add("[3.1.2 Ciclos - Invariante extraído] Se movió '" + movida.aTAC()
                                        + "' fuera del ciclo " + qFin.resultado);
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return cambio;
    }

    // ════════════════════════════════════════════════════════════════════════
    //  3.1.4 OPTIMIZACIÓN DE MIRILLA (PEEPHOLE)
    // ════════════════════════════════════════════════════════════════════════

    private boolean optimizacionDeMirilla() {
        boolean cambio = false;

        // Contar cuántas veces se lee cada temporal para poder fusionar temporales de un solo uso
        Map<String, Integer> usosLectura = new HashMap<>();
        for (GeneradorCodigoIntermedio.Cuadruplo q : optimizados) {
            if (q.arg1 != null && !q.op.equals("call")) usosLectura.merge(q.arg1, 1, Integer::sum);
            if (q.arg2 != null && !q.op.equals("call")) usosLectura.merge(q.arg2, 1, Integer::sum);
        }

        List<GeneradorCodigoIntermedio.Cuadruplo> nuevaLista = new ArrayList<>();

        for (int i = 0; i < optimizados.size(); i++) {
            GeneradorCodigoIntermedio.Cuadruplo actual = optimizados.get(i);
            GeneradorCodigoIntermedio.Cuadruplo siguiente = (i + 1 < optimizados.size()) ? optimizados.get(i + 1) : null;

            // 1) Eliminar autocopia: x = x
            if (actual.op.equals("=") && actual.resultado != null && actual.resultado.equals(actual.arg1)) {
                bitacora.add("[3.1.4 Mirilla - Autocopia] Eliminado: " + actual.aTAC());
                cambio = true;
                continue;
            }

            // 2) Fusión de temporal de un solo uso: t5 = t2 + t2; a = t5  ==>  a = t2 + t2
            if (siguiente != null
                    && actual.resultado != null && esTemporal(actual.resultado)
                    && (esOperadorBinario(actual.op) || esOperadorUnario(actual.op))
                    && siguiente.op.equals("=")
                    && actual.resultado.equals(siguiente.arg1)
                    && usosLectura.getOrDefault(actual.resultado, 0) == 1) {
                String antes = actual.aTAC() + "; " + siguiente.aTAC();
                actual.resultado = siguiente.resultado;
                bitacora.add("[3.1.4 Mirilla - Fusión temporal] " + antes + "  ==>  " + actual.aTAC());
                nuevaLista.add(actual);
                i++; // Saltar la asignación redundante
                cambio = true;
                continue;
            }

            // 3) Condición constante verdadera: if true goto L1 -> goto L1
            if (actual.op.equals("if") && "true".equals(actual.arg1)) {
                bitacora.add("[3.1.4 Mirilla - Salto constante] " + actual.aTAC() + "  ==>  goto " + actual.resultado);
                actual.op = "goto";
                actual.arg1 = null;
                cambio = true;
            }

            // 4) Condición constante falsa: if false goto L1 -> eliminar
            if (actual.op.equals("if") && "false".equals(actual.arg1)) {
                bitacora.add("[3.1.4 Mirilla - Salto falso] Eliminado: " + actual.aTAC());
                cambio = true;
                continue;
            }

            // 5) Salto a la instrucción inmediatamente siguiente: goto L1; L1:
            if (actual.op.equals("goto") && siguiente != null
                    && siguiente.op.equals("label") && actual.resultado.equals(siguiente.resultado)) {
                bitacora.add("[3.1.4 Mirilla - Salto redundante] Eliminado: " + actual.aTAC() + " (sigue " + siguiente.resultado + ":)");
                cambio = true;
                continue;
            }

            nuevaLista.add(actual);
        }

        if (cambio) {
            optimizados = nuevaLista;
        }
        return cambio;
    }

    // ════════════════════════════════════════════════════════════════════════
    //  3.1.3 OPTIMIZACIONES GLOBALES (Inalcanzable y Código Muerto)
    // ════════════════════════════════════════════════════════════════════════

    private boolean eliminacionCodigoInalcanzable() {
        boolean cambio = false;

        List<GeneradorCodigoIntermedio.Cuadruplo> limpia = new ArrayList<>();
        boolean inalcanzable = false;
        for (GeneradorCodigoIntermedio.Cuadruplo q : optimizados) {
            if (q.op.equals("label")) {
                inalcanzable = false;
                limpia.add(q);
            } else if (inalcanzable) {
                bitacora.add("[3.1.3 Global - Código inalcanzable] Eliminado: " + q.aTAC());
                cambio = true;
            } else {
                limpia.add(q);
                if (q.op.equals("goto")) {
                    inalcanzable = true;
                }
            }
        }
        optimizados = limpia;

        Set<String> etiquetasUsadas = new HashSet<>();
        for (GeneradorCodigoIntermedio.Cuadruplo q : optimizados) {
            if (q.op.equals("goto") || q.op.equals("if")) {
                etiquetasUsadas.add(q.resultado);
            }
        }

        List<GeneradorCodigoIntermedio.Cuadruplo> sinHuerfanas = new ArrayList<>();
        for (GeneradorCodigoIntermedio.Cuadruplo q : optimizados) {
            if (q.op.equals("label") && !etiquetasUsadas.contains(q.resultado)) {
                bitacora.add("[3.1.3 Global - Etiqueta no usada] Eliminada: " + q.aTAC());
                cambio = true;
            } else {
                sinHuerfanas.add(q);
            }
        }
        optimizados = sinHuerfanas;

        return cambio;
    }

    private boolean eliminacionCodigoMuerto() {
        Set<String> leidos = new HashSet<>();
        for (GeneradorCodigoIntermedio.Cuadruplo q : optimizados) {
            if (q.arg1 != null && !q.op.equals("call")) leidos.add(q.arg1);
            if (q.arg2 != null && !q.op.equals("call")) leidos.add(q.arg2);
        }

        boolean cambio = false;
        List<GeneradorCodigoIntermedio.Cuadruplo> nueva = new ArrayList<>();
        for (GeneradorCodigoIntermedio.Cuadruplo q : optimizados) {
            boolean esTemporalMuerto = q.resultado != null
                    && esTemporal(q.resultado)
                    && !q.op.equals("call")
                    && !leidos.contains(q.resultado);

            if (esTemporalMuerto) {
                bitacora.add("[3.1.3 Global - Código muerto] Eliminado temporal sin uso: " + q.aTAC());
                cambio = true;
            } else {
                nueva.add(q);
            }
        }

        if (cambio) {
            optimizados = nueva;
        }
        return cambio;
    }

    // ════════════════════════════════════════════════════════════════════════
    //  3.2.1 ANÁLISIS DE COSTOS Y COMPARATIVA VISUAL
    // ════════════════════════════════════════════════════════════════════════

    private static class Metricas {
        int totalInstrucciones;
        int temporalesUsados;
        int saltosYEtiquetas;
        int costoEjecucion;
    }

    private Metricas calcularMetricas(List<GeneradorCodigoIntermedio.Cuadruplo> lista) {
        Metricas m = new Metricas();
        Set<String> temps = new HashSet<>();

        for (GeneradorCodigoIntermedio.Cuadruplo q : lista) {
            m.totalInstrucciones++;
            if (q.resultado != null && esTemporal(q.resultado)) {
                temps.add(q.resultado);
            }
            if (q.op.equals("label") || q.op.equals("goto") || q.op.equals("if")) {
                m.saltosYEtiquetas++;
            }
            m.costoEjecucion += costoInstruccion(q);
        }
        m.temporalesUsados = temps.size();
        return m;
    }

    private int costoInstruccion(GeneradorCodigoIntermedio.Cuadruplo q) {
        switch (q.op) {
            case "label": return 0;
            case "=":     return 1;
            case "goto":  return 1;
            case "if":    return 2;
            case "+":
            case "-":     return 2;
            case "*":
            case "/":     return 4;
            case "param": return 1;
            case "call":  return 5;
            default:      return 2;
        }
    }

    public void imprimirComparativa() {
        System.out.println("\n" + "═".repeat(96));
        System.out.println("  FASE 4: OPTIMIZACIÓN DE CÓDIGO INTERMEDIO (SIN OPTIMIZAR vs OPTIMIZADO)");
        System.out.println("═".repeat(96));

        // 1. Bitácora de transformaciones
        System.out.println("\n▶  BITÁCORA DE OPTIMIZACIONES APLICADAS (" + bitacora.size() + " mejoras)");
        System.out.println("─".repeat(96));
        if (bitacora.isEmpty()) {
            System.out.println("  (El código ya estaba óptimo; no se requirieron transformaciones)");
        } else {
            for (int i = 0; i < bitacora.size(); i++) {
                System.out.printf("  %2d. %s%n", i + 1, bitacora.get(i));
            }
        }

        // 2. Comparativa lado a lado en TAC
        int anchoCol = 44;
        System.out.println("\n▶  COMPARATIVA DE CÓDIGO DE TRES DIRECCIONES (TAC)");
        System.out.println("─".repeat(96));
        System.out.printf("  %-" + anchoCol + "s | %-" + anchoCol + "s%n",
                "SIN OPTIMIZAR (" + originales.size() + " inst.)",
                "OPTIMIZADO (" + optimizados.size() + " inst.)");
        System.out.println("  " + "─".repeat(anchoCol) + "─┼─" + "─".repeat(anchoCol));

        int maxFilas = Math.max(originales.size(), optimizados.size());
        for (int i = 0; i < maxFilas; i++) {
            String izq = (i < originales.size())
                    ? recortar(String.format("%2d: %s", i + 1, originales.get(i).aTAC()), anchoCol) : "";
            String der = (i < optimizados.size())
                    ? recortar(String.format("%2d: %s", i + 1, optimizados.get(i).aTAC()), anchoCol) : "";
            System.out.printf("  %-" + anchoCol + "s | %-" + anchoCol + "s%n", izq, der);
        }

        // 3. Bloque limpio de TAC Optimizado
        System.out.println("\n╔══════════════════════════════════════════════════════╗");
        System.out.println("║      CÓDIGO DE TRES DIRECCIONES (TAC) OPTIMIZADO     ║");
        System.out.println("╠══════════════════════════════════════════════════════╣");
        for (GeneradorCodigoIntermedio.Cuadruplo q : optimizados) {
            System.out.println("  " + q.aTAC());
        }
        System.out.println("╚══════════════════════════════════════════════════════╝");

        // 4. Cuádruplos Optimizados
        System.out.println("\n╔══════════════════════════════════════════════════════╗");
        System.out.println("║                CUÁDRUPLOS OPTIMIZADOS                ║");
        System.out.println("╠══════════════════════════════════════════════════════╣");
        System.out.printf("  %-8s | %-12s | %-12s | %s%n", "OP", "ARG1", "ARG2", "RESULTADO");
        System.out.println("  " + "─".repeat(52));
        for (GeneradorCodigoIntermedio.Cuadruplo q : optimizados) {
            System.out.println("  " + q);
        }
        System.out.println("╚══════════════════════════════════════════════════════╝");

        // 5. Reporte de Costos (3.2.1)
        Metricas antes = calcularMetricas(originales);
        Metricas despues = calcularMetricas(optimizados);

        double ahorroInst = (antes.totalInstrucciones > 0)
                ? ((antes.totalInstrucciones - despues.totalInstrucciones) * 100.0 / antes.totalInstrucciones) : 0;
        double ahorroCosto = (antes.costoEjecucion > 0)
                ? ((antes.costoEjecucion - despues.costoEjecucion) * 100.0 / antes.costoEjecucion) : 0;

        System.out.println("\n╔════════════════════════════════════════════════════════════════════╗");
        System.out.println("║               REPORTE DE COSTOS DE EJECUCIÓN (3.2.1)               ║");
        System.out.println("╠═══════════════════════════════╦═══════════╦════════════╦═══════════╣");
        System.out.printf("║ %-29s ║ %-9s ║ %-10s ║ %-9s ║%n", "MÉTRICA", "ORIGINAL", "OPTIMIZADO", "AHORRO");
        System.out.println("╠═══════════════════════════════╬═══════════╬════════════╬═══════════╣");
        System.out.printf("║ %-29s ║ %9d ║ %10d ║ %8.1f%% ║%n",
                "Instrucciones (Cuádruplos)", antes.totalInstrucciones, despues.totalInstrucciones, ahorroInst);
        System.out.printf("║ %-29s ║ %9d ║ %10d ║ %9d ║%n",
                "Temporales (Memoria/Registros)", antes.temporalesUsados, despues.temporalesUsados,
                antes.temporalesUsados - despues.temporalesUsados);
        System.out.printf("║ %-29s ║ %9d ║ %10d ║ %9d ║%n",
                "Saltos y Etiquetas", antes.saltosYEtiquetas, despues.saltosYEtiquetas,
                antes.saltosYEtiquetas - despues.saltosYEtiquetas);
        System.out.printf("║ %-29s ║ %9d ║ %10d ║ %8.1f%% ║%n",
                "Costo Estimado (Ciclos)", antes.costoEjecucion, despues.costoEjecucion, ahorroCosto);
        System.out.println("╚═══════════════════════════════╩═══════════╩════════════╩═══════════╝");
    }

    // ════════════════════════════════════════════════════════════════════════
    //  UTILIDADES AUXILIARES
    // ════════════════════════════════════════════════════════════════════════

    private String recortar(String texto, int max) {
        return (texto.length() > max) ? texto.substring(0, max - 3) + "..." : texto;
    }

    private boolean esTemporal(String s) {
        return s != null && s.matches("t\\d+");
    }

    private boolean esConstante(String s) {
        return esNumero(s) || esBooleano(s)
                || (s != null && s.startsWith("\"") && s.endsWith("\""));
    }

    private boolean esOperadorUnario(String op) {
        return op.equals("-") || op.equals("!");
    }

    private boolean esOperadorBinario(String op) {
        return op.equals("+") || op.equals("-") || op.equals("*") || op.equals("/")
                || op.equals(">") || op.equals("<") || op.equals(">=") || op.equals("<=")
                || op.equals("==") || op.equals("!=") || op.equals("&&") || op.equals("||");
    }

    private boolean esConmutativo(String op) {
        return op.equals("+") || op.equals("*") || op.equals("==")
                || op.equals("!=") || op.equals("&&") || op.equals("||");
    }

    private boolean esRelacionalOLogico(String op) {
        return op.equals(">") || op.equals("<") || op.equals(">=") || op.equals("<=")
                || op.equals("==") || op.equals("!=") || op.equals("&&") || op.equals("||");
    }

    private boolean esNumero(String s) {
        if (s == null) return false;
        try {
            Double.parseDouble(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private boolean esBooleano(String s) {
        return "true".equals(s) || "false".equals(s);
    }

    private boolean esCero(String s) {
        return esNumero(s) && Double.parseDouble(s) == 0.0;
    }

    private boolean esUno(String s) {
        return esNumero(s) && Double.parseDouble(s) == 1.0;
    }

    private boolean esDos(String s) {
        return esNumero(s) && Double.parseDouble(s) == 2.0;
    }

    private String formatearNumero(double v) {
        return (v == Math.floor(v) && !Double.isInfinite(v))
                ? String.valueOf((long) v)
                : String.valueOf(v);
    }

    private String evaluarNumerica(String op, double a, double b) {
        switch (op) {
            case "+":  return formatearNumero(a + b);
            case "-":  return formatearNumero(a - b);
            case "*":  return formatearNumero(a * b);
            case "/":  return (b != 0) ? formatearNumero(a / b) : null;
            case ">":  return String.valueOf(a > b);
            case "<":  return String.valueOf(a < b);
            case ">=": return String.valueOf(a >= b);
            case "<=": return String.valueOf(a <= b);
            case "==": return String.valueOf(a == b);
            case "!=": return String.valueOf(a != b);
            default:   return null;
        }
    }

    private String evaluarBooleana(String op, boolean a, boolean b) {
        switch (op) {
            case "&&": return String.valueOf(a && b);
            case "||": return String.valueOf(a || b);
            case "==": return String.valueOf(a == b);
            case "!=": return String.valueOf(a != b);
            default:   return null;
        }
    }

    public void guardarArchivoOpt(String rutaArchivo) throws java.io.IOException {
        java.io.PrintStream consoleOut = System.out;
        try (java.io.PrintStream fileOut = new java.io.PrintStream(rutaArchivo)) {
            System.setOut(fileOut);
            imprimirComparativa();
        } finally {
            System.setOut(consoleOut);
        }
    }
}