/**
 * ErrorSintactico.java
 * ──────────────────────────────────────────────────────────────────────────────
 * Excepción no verificada que el Parser lanza cada vez que detecta una
 * violación a la gramática del lenguaje.
 *
 * El mensaje incluye siempre:
 *   • el número de línea del token problemático
 *   • el lexema que causó el error
 *   • una descripción legible del problema
 *
 * El manejador de errores del Parser la captura, la registra en la lista
 * de errores y decide si continuar (recuperación en pánico) o abortar.
 * ──────────────────────────────────────────────────────────────────────────────
 */
public class ErrorSintactico extends RuntimeException {

    /** Número de línea donde ocurrió el error */
    public final int linea;

    /** Token que estaba presente cuando se detectó el error */
    public final Token tokenProblematico;

    /**
     * @param linea              línea en el fuente
     * @param tokenProblematico  token que causó el error
     * @param mensaje            descripción del problema
     */
    public ErrorSintactico(int linea, Token tokenProblematico, String mensaje) {
        super(mensaje);
        this.linea             = linea;
        this.tokenProblematico = tokenProblematico;
    }

    /**
     * Representación completa del error, lista para imprimirse.
     */
    @Override
    public String toString() {
        String lexema = (tokenProblematico != null)
                ? "[" + tokenProblematico.lexema + "]"
                : "[EOF]";
        return String.format("Error sintactico  |  Linea %d  |  Token: %-20s |  %s",
                linea, lexema, getMessage());
    }
}
