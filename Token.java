/**
 * Token.java
 * ──────────────────────────────────────────────────────────────────────────────
 * Representa una unidad léxica producida por el Scanner.
 * El analizador sintáctico consume una lista de estos objetos.
 * ──────────────────────────────────────────────────────────────────────────────
 */
public class Token {
    /** Categoría gramatical del token */
    final TipoToken tipo;

    /** Texto original tal como aparece en el fuente */
    final String lexema;

    /** Valor literal (Double para números, String para cadenas; null si no aplica) */
    final Object literal;

    /** Número de línea donde fue reconocido (para mensajes de error) */
    final int linea;

    /**
     * Referencia numérica:
     *  - Para palabras reservadas y operadores: ID fijo de TipoToken
     *  - Para identificadores: ID asignado dinámicamente (≥ 100) por el Scanner
     */
    final int ref;

    public Token(TipoToken tipo, String lexema, Object literal, int linea, int ref) {
        this.tipo    = tipo;
        this.lexema  = lexema;
        this.literal = literal;
        this.linea   = linea;
        this.ref     = ref;
    }

    @Override
    public String toString() {
        return String.format("Linea %d: %-20s (REF: %3d) | Lexema: [%s] | Valor: %s",
                linea, tipo, ref, lexema, literal);
    }
}
