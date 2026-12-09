/**
 * TipoToken.java
 * ──────────────────────────────────────────────────────────────────────────────
 * Enumeración de todos los tipos de token reconocidos por el lenguaje.
 * Cada constante lleva un campo `id` numérico que coincide con la tabla
 * de símbolos entregada por el analizador léxico.
 * ──────────────────────────────────────────────────────────────────────────────
 */
public enum TipoToken {
    // ── Palabras reservadas ─────────────────────────────────────────────────
    ENTERO(1),
    FLOTANTE(2),
    CHAR(3),
    CAD(4),
    BOOL(5),
    LEER(6),
    IMPRIMIR(7),
    SI(8),
    SINO(9),
    MIENTRAS(10),
    PARA(11),
    RETORNAR(12),
    DECLARA(13),
    INIC(14),
    FIN(15),
    VERDADERO(16),
    FALSO(17),
    NULO(18),

    // ── Delimitadores y puntuación ───────────────────────────────────────────
    PARENTESIS_IZQ(19),
    PARENTESIS_DER(20),
    LLAVE_IZQ(21),
    LLAVE_DER(22),
    PUNTO_Y_COMA(23),

    // ── Operadores aritméticos ───────────────────────────────────────────────
    MAS(24),
    MENOS(25),
    ESTRELLA(26),
    DIAGONAL(27),

    // ── Operadores relacionales ──────────────────────────────────────────────
    MAYOR(28),
    MENOR(29),
    IGUAL(30),
    IGUAL_IGUAL(31),
    DIFERENTE(32),

    // ── Operadores lógicos ───────────────────────────────────────────────────
    AND(33),
    OR(34),
    NEGACION(35),

    // ── Literales y nombres ──────────────────────────────────────────────────
    IDENTIFICADOR(100),   // IDs de identificador arrancan en 100 (asignados dinámicamente)
    NUMERO(200),          // Literal numérico (entero o flotante)
    CADENA(201),          // Literal de cadena de caracteres

    // ── Fin de archivo ───────────────────────────────────────────────────────
    EOF(999);

    /** Identificador numérico usado en la tabla de símbolos */
    public final int id;

    TipoToken(int id) {
        this.id = id;
    }
}
