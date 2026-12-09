import java.util.*;

/**
 * TablaSimbolos.java
 * ──────────────────────────────────────────────────────────────────────────────
 * Tabla de símbolos construida y enriquecida durante el análisis sintáctico.
 *
 * El Scanner ya asignó referencias numéricas (≥ 100) a cada identificador.
 * El Parser agrega la información de tipo declarada explícitamente con las
 * palabras reservadas  entero | flotante | char | cad | bool.
 *
 * Cada entrada almacena:
 *   • nombre   – lexema del identificador
 *   • refId    – referencia numérica asignada por el Scanner
 *   • tipo     – tipo declarado ("entero", "flotante", "char", "cad", "bool")
 *                o  "?"  si todavía no ha sido declarado
 *   • linea    – línea de la declaración
 * ──────────────────────────────────────────────────────────────────────────────
 */
public class TablaSimbolos {

    // ── Entrada de la tabla ──────────────────────────────────────────────────

    public static class Entrada {
        public String nombre;
        public int    refId;
        public String tipo;       // tipo de dato declarado
        public int    lineaDecl;  // línea donde fue declarado

        public Entrada(String nombre, int refId, String tipo, int lineaDecl) {
            this.nombre    = nombre;
            this.refId     = refId;
            this.tipo      = tipo;
            this.lineaDecl = lineaDecl;
        }

        @Override
        public String toString() {
            return String.format("  %-15s | REF: %3d | TIPO: %-8s | Linea decl.: %d",
                    nombre, refId, tipo, lineaDecl);
        }
    }

    // ── Almacenamiento interno (clave = nombre del identificador) ────────────

    private final Map<String, Entrada> tabla = new LinkedHashMap<>();

    // ── API pública ──────────────────────────────────────────────────────────

    /**
     * Registra un identificador descubierto por el Scanner (tipo aún desconocido).
     * Si ya existe una entrada para ese nombre no se sobreescribe.
     *
     * @param nombre  lexema del identificador
     * @param refId   referencia numérica asignada por el Scanner
     * @param linea   línea donde apareció por primera vez
     */
    public void registrar(String nombre, int refId, int linea) {
        if (!tabla.containsKey(nombre)) {
            tabla.put(nombre, new Entrada(nombre, refId, "?", linea));
        }
    }

    /**
     * Agrega o actualiza el tipo de un identificador durante el análisis
     * sintáctico (cuando se procesa una declaración  tipo  id ;).
     *
     * @param nombre     lexema del identificador
     * @param refId      referencia numérica (para crear la entrada si no existe)
     * @param tipo       tipo de dato ("entero", "flotante", …)
     * @param lineaDecl  línea de la declaración
     */
    public void declarar(String nombre, int refId, String tipo, int lineaDecl) {
        if (tabla.containsKey(nombre)) {
            tabla.get(nombre).tipo      = tipo;
            tabla.get(nombre).lineaDecl = lineaDecl;
        } else {
            tabla.put(nombre, new Entrada(nombre, refId, tipo, lineaDecl));
        }
    }

    /**
     * Devuelve la entrada asociada a un nombre, o null si no existe.
     */
    public Entrada buscar(String nombre) {
        return tabla.get(nombre);
    }

    /**
     * Indica si un identificador ya fue declarado con tipo conocido.
     */
    public boolean estaDeclarado(String nombre) {
        Entrada e = tabla.get(nombre);
        return e != null && !e.tipo.equals("?");
    }

    /**
     * Imprime la tabla completa en stdout con formato tabular.
     */
    public void imprimir() {
        System.out.println("\n╔══════════════════════════════════════════════════════╗");
        System.out.println("║              TABLA DE SÍMBOLOS (Parser)              ║");
        System.out.println("╠══════════════════════════════════════════════════════╣");
        if (tabla.isEmpty()) {
            System.out.println("║  (vacia)                                             ║");
        } else {
            System.out.printf("  %-15s | %-8s | %-8s | %s%n",
                    "NOMBRE", "REF", "TIPO", "LINEA DECL.");
            System.out.println("  " + "─".repeat(52));
            for (Entrada e : tabla.values()) {
                System.out.println(e);
            }
        }
        System.out.println("╚══════════════════════════════════════════════════════╝");
    }

    /** Devuelve una copia de todos los valores para inspección externa */
    public Collection<Entrada> entradas() {
        return Collections.unmodifiableCollection(tabla.values());
    }
}
