import java.util.*;

/**
 * Parser.java
 * ══════════════════════════════════════════════════════════════════════════════
 * Analizador Sintáctico Descendente Recursivo para el lenguaje "Marte".
 *
 * ── Gramática inferida ──────────────────────────────────────────────────────
 *
 *  programa         → "declara" bloque_decl "inic" bloque_instr "fin"
 *
 *  bloque_decl      → declaracion*
 *  declaracion      → tipo IDENTIFICADOR ";"
 *  tipo             → "entero" | "flotante" | "char" | "cad" | "bool"
 *
 *  bloque_instr     → sentencia*
 *  sentencia        → asignacion
 *                   | imprimir
 *                   | leer
 *                   | retornar
 *                   | si
 *                   | para
 *                   | mientras
 *
 *  asignacion       → IDENTIFICADOR "=" expresion ";"
 *  imprimir         → "imprimir" "(" expresion ")" ";"
 *  leer             → "leer" "(" IDENTIFICADOR ")" ";"
 *  retornar         → "retornar" expresion ";"
 *
 *  si               → "si" "(" expresion ")" "{" bloque_instr "}"
 *                     ( "sino" "{" bloque_instr "}" )?
 *
 *  para             → "para" "(" asignacion_simple ";" expresion ";"
 *                             asignacion_simple ")" "{" bloque_instr "}"
 *  asignacion_simple → IDENTIFICADOR "=" expresion
 *
 *  mientras         → "mientras" "(" expresion ")" "{" bloque_instr "}"
 *
 *  ── Expresiones (precedencia ascendente) ──────────────────────────────────
 *
 *  expresion        → logica_o
 *  logica_o         → logica_y ( "||" logica_y )*
 *  logica_y         → igualdad  ( "&&"  igualdad )*
 *  igualdad         → relacion  ( ( "==" | "!=" ) relacion )*
 *  relacion         → adicion   ( ( "<" | ">" ) adicion )*
 *  adicion          → termino   ( ( "+" | "-" ) termino )*
 *  termino          → unaria    ( ( "*" | "/" ) unaria )*
 *  unaria           → "!" unaria | primaria
 *  primaria         → NUMERO | CADENA | "verdadero" | "falso" | "nulo"
 *                   | IDENTIFICADOR | "(" expresion ")"
 *
 * ── Manejo de errores ───────────────────────────────────────────────────────
 *  • Se utiliza recuperación en modo pánico: al detectar un error se lanza
 *    ErrorSintactico; el manejador de nivel superior lo registra y sincroniza
 *    el stream hasta un token de recuperación (";" o "}") para continuar.
 *  • Todos los errores se acumulan en `listaErrores`; al final se imprimen.
 * ══════════════════════════════════════════════════════════════════════════════
 */
public class Parser {

    // ── Estado interno ───────────────────────────────────────────────────────

    /** Lista de tokens producida por el Scanner */
    private final List<Token> tokens;

    /** Posición del token actual */
    private int actual = 0;

    /** Tabla de símbolos compartida con el Scanner (se enriquece aquí) */
    private final TablaSimbolos tablaSimbolos;

    /** Errores acumulados durante el análisis */
    private final List<ErrorSintactico> listaErrores = new ArrayList<>();

    // ── Constructor ──────────────────────────────────────────────────────────

    /**
     * @param tokens        lista de tokens del Scanner (debe terminar con EOF)
     * @param tablaSimbolos tabla pre-poblada con los identificadores reconocidos
     */
    public Parser(List<Token> tokens, TablaSimbolos tablaSimbolos) {
        this.tokens        = tokens;
        this.tablaSimbolos = tablaSimbolos;
    }

    // ════════════════════════════════════════════════════════════════════════
    //  PUNTO DE ENTRADA
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Ejecuta el análisis completo y devuelve el nodo raíz del AST.
     * Siempre devuelve un objeto (aunque parcial) para que el llamador
     * pueda seguir trabajando con la estructura producida hasta el error.
     *
     * @return raíz del AST o null si el archivo está vacío / sólo hay EOF
     */
    public NodoAST.Programa parsear() {
        try {
            NodoAST.Programa prog = parsearPrograma();
            consumir(TipoToken.EOF, "Se esperaba el fin del archivo.");
            return prog;
        } catch (ErrorSintactico e) {
            registrarError(e);
            return null;
        }
    }

    /** Devuelve la lista de errores encontrados */
    public List<ErrorSintactico> errores() {
        return Collections.unmodifiableList(listaErrores);
    }

    /** ¿Se encontraron errores? */
    public boolean hayErrores() {
        return !listaErrores.isEmpty();
    }

    // ════════════════════════════════════════════════════════════════════════
    //  REGLAS GRAMATICALES (descendente recursivo)
    // ════════════════════════════════════════════════════════════════════════

    // ── programa ─────────────────────────────────────────────────────────────
    /**
     * programa → "declara" bloque_decl "inic" bloque_instr "fin"
     */
    private NodoAST.Programa parsearPrograma() {
        int linea = tokenActual().linea;

        consumir(TipoToken.DECLARA, "El programa debe comenzar con 'declara'.");
        NodoAST.BloqueDeclaracion decl = parsearBloqueDeclaracion();

        consumir(TipoToken.INIC, "Se esperaba 'inic' despues de las declaraciones.");
        NodoAST.BloqueInstrucciones instr = parsearBloqueInstrucciones();

        consumir(TipoToken.FIN, "Se esperaba 'fin' al terminar el bloque de instrucciones.");

        return new NodoAST.Programa(decl, instr, linea);
    }

    // ── bloque_decl ──────────────────────────────────────────────────────────
    /**
     * bloque_decl → declaracion*
     * Se detiene cuando el siguiente token NO es un tipo de dato.
     */
    private NodoAST.BloqueDeclaracion parsearBloqueDeclaracion() {
        int linea = tokenActual().linea;
        List<NodoAST.Declaracion> lista = new ArrayList<>();

        while (esTipo(tokenActual().tipo)) {
            try {
                lista.add(parsearDeclaracion());
            } catch (ErrorSintactico e) {
                registrarError(e);
                sincronizar(TipoToken.PUNTO_Y_COMA); // avanzar hasta ";"
                if (verificar(TipoToken.PUNTO_Y_COMA)) avanzar();
            }
        }
        return new NodoAST.BloqueDeclaracion(lista, linea);
    }

    /**
     * declaracion → tipo IDENTIFICADOR ";"
     */
    private NodoAST.Declaracion parsearDeclaracion() {
        Token tokenTipo = tokenActual();
        String tipo = tokenTipo.lexema;
        avanzar(); // consumir el tipo

        Token tokenId = consumir(TipoToken.IDENTIFICADOR,
                "Se esperaba el nombre de la variable despues de '" + tipo + "'.");

        // Enriquecer la tabla de símbolos con el tipo declarado
        tablaSimbolos.declarar(tokenId.lexema, tokenId.ref, tipo, tokenId.linea);

        consumir(TipoToken.PUNTO_Y_COMA,
                "Se esperaba ';' al final de la declaracion de '" + tokenId.lexema + "'.");

        return new NodoAST.Declaracion(tipo, tokenId.lexema, tokenId.ref, tokenTipo.linea);
    }

    // ── bloque_instr ─────────────────────────────────────────────────────────
    /**
     * bloque_instr → sentencia*
     * Se detiene ante "fin", "}" o EOF.
     */
    private NodoAST.BloqueInstrucciones parsearBloqueInstrucciones() {
        int linea = tokenActual().linea;
        List<NodoAST> sentencias = new ArrayList<>();

        while (!verificar(TipoToken.FIN)
                && !verificar(TipoToken.LLAVE_DER)
                && !verificar(TipoToken.EOF)) {
            try {
                NodoAST s = parsearSentencia();
                if (s != null) sentencias.add(s);
            } catch (ErrorSintactico e) {
                registrarError(e);
                // Recuperación en pánico: avanzar hasta ";" o "}"
                sincronizar(TipoToken.PUNTO_Y_COMA, TipoToken.LLAVE_DER);
                if (verificar(TipoToken.PUNTO_Y_COMA)) avanzar();
            }
        }
        return new NodoAST.BloqueInstrucciones(sentencias, linea);
    }

    /**
     * sentencia → asignacion | imprimir | leer | retornar | si | para | mientras
     */
    private NodoAST parsearSentencia() {
        switch (tokenActual().tipo) {
            case IMPRIMIR:  return parsearImprimir();
            case LEER:      return parsearLeer();
            case RETORNAR:  return parsearRetornar();
            case SI:        return parsearSi();
            case PARA:      return parsearPara();
            case MIENTRAS:  return parsearMientras();
            case IDENTIFICADOR: return parsearAsignacion();
            default:
                throw error(tokenActual(),
                        "Token inesperado '" + tokenActual().lexema
                        + "'. Se esperaba una sentencia.");
        }
    }

    // ── imprimir ─────────────────────────────────────────────────────────────
    /**
     * imprimir → "imprimir" "(" expresion ")" ";"
     */
    private NodoAST.Imprimir parsearImprimir() {
        int linea = tokenActual().linea;
        consumir(TipoToken.IMPRIMIR, "Se esperaba 'imprimir'.");
        consumir(TipoToken.PARENTESIS_IZQ, "Se esperaba '(' despues de 'imprimir'.");
        NodoAST arg = parsearExpresion();
        consumir(TipoToken.PARENTESIS_DER, "Se esperaba ')' despues del argumento de 'imprimir'.");
        consumir(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' despues de 'imprimir(...)'.");
        return new NodoAST.Imprimir(arg, linea);
    }

    // ── leer ─────────────────────────────────────────────────────────────────
    /**
     * leer → "leer" "(" IDENTIFICADOR ")" ";"
     */
    private NodoAST.Leer parsearLeer() {
        int linea = tokenActual().linea;
        consumir(TipoToken.LEER, "Se esperaba 'leer'.");
        consumir(TipoToken.PARENTESIS_IZQ, "Se esperaba '(' despues de 'leer'.");
        Token id = consumir(TipoToken.IDENTIFICADOR,
                "Se esperaba un identificador dentro de 'leer(...)'.");
        consumir(TipoToken.PARENTESIS_DER, "Se esperaba ')' despues del identificador en 'leer'.");
        consumir(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' despues de 'leer(...)'.");
        return new NodoAST.Leer(id.lexema, id.ref, linea);
    }

    // ── retornar ─────────────────────────────────────────────────────────────
    /**
     * retornar → "retornar" expresion ";"
     */
    private NodoAST.Retornar parsearRetornar() {
        int linea = tokenActual().linea;
        consumir(TipoToken.RETORNAR, "Se esperaba 'retornar'.");
        NodoAST val = parsearExpresion();
        consumir(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' despues de 'retornar <expr>'.");
        return new NodoAST.Retornar(val, linea);
    }

    // ── asignacion ───────────────────────────────────────────────────────────
    /**
     * asignacion → IDENTIFICADOR "=" expresion ";"
     */
    private NodoAST.Asignacion parsearAsignacion() {
        Token id = consumir(TipoToken.IDENTIFICADOR,
                "Se esperaba un identificador al inicio de la asignacion.");

        // Advertencia semántica leve: uso de variable no declarada
        if (!tablaSimbolos.estaDeclarado(id.lexema)) {
            System.err.println("Advertencia semantica  |  Linea " + id.linea
                    + "  |  Variable '" + id.lexema + "' usada sin declaracion previa.");
        }

        consumir(TipoToken.IGUAL, "Se esperaba '=' en la asignacion.");
        NodoAST valor = parsearExpresion();
        consumir(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' al final de la asignacion.");
        return new NodoAST.Asignacion(id.lexema, id.ref, valor, id.linea);
    }

    /**
     * asignacion_simple → IDENTIFICADOR "=" expresion
     * (versión sin ";" para usar dentro del encabezado del 'para')
     */
    private NodoAST.Asignacion parsearAsignacionSimple() {
        Token id = consumir(TipoToken.IDENTIFICADOR,
                "Se esperaba un identificador en el encabezado del 'para'.");
        consumir(TipoToken.IGUAL, "Se esperaba '=' en la asignacion dentro del 'para'.");
        NodoAST valor = parsearExpresion();
        return new NodoAST.Asignacion(id.lexema, id.ref, valor, id.linea);
    }

    // ── si ───────────────────────────────────────────────────────────────────
    /**
     * si → "si" "(" expresion ")" "{" bloque_instr "}" ( "sino" "{" bloque_instr "}" )?
     */
    private NodoAST.Si parsearSi() {
        int linea = tokenActual().linea;
        consumir(TipoToken.SI, "Se esperaba 'si'.");
        consumir(TipoToken.PARENTESIS_IZQ, "Se esperaba '(' despues de 'si'.");
        NodoAST cond = parsearExpresion();
        consumir(TipoToken.PARENTESIS_DER, "Se esperaba ')' despues de la condicion del 'si'.");
        consumir(TipoToken.LLAVE_IZQ, "Se esperaba '{' para abrir el bloque del 'si'.");
        NodoAST.BloqueInstrucciones bloqueSi = parsearBloqueInstrucciones();
        consumir(TipoToken.LLAVE_DER, "Se esperaba '}' para cerrar el bloque del 'si'.");

        NodoAST.BloqueInstrucciones bloqueSino = null;
        if (verificar(TipoToken.SINO)) {
            avanzar(); // consumir "sino"
            consumir(TipoToken.LLAVE_IZQ, "Se esperaba '{' despues de 'sino'.");
            bloqueSino = parsearBloqueInstrucciones();
            consumir(TipoToken.LLAVE_DER, "Se esperaba '}' para cerrar el bloque del 'sino'.");
        }

        return new NodoAST.Si(cond, bloqueSi, bloqueSino, linea);
    }

    // ── para ─────────────────────────────────────────────────────────────────
    /**
     * para → "para" "(" asig_simple ";" expresion ";" asig_simple ")" "{" bloque_instr "}"
     */
    private NodoAST.Para parsearPara() {
        int linea = tokenActual().linea;
        consumir(TipoToken.PARA, "Se esperaba 'para'.");
        consumir(TipoToken.PARENTESIS_IZQ, "Se esperaba '(' después de 'para'.");

        NodoAST.Asignacion init = parsearAsignacionSimple();
        consumir(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' despues de la inicializacion del 'para'.");

        NodoAST cond = parsearExpresion();
        consumir(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' despues de la condicion del 'para'.");

        NodoAST.Asignacion incr = parsearAsignacionSimple();
        consumir(TipoToken.PARENTESIS_DER, "Se esperaba ')' para cerrar el encabezado del 'para'.");

        consumir(TipoToken.LLAVE_IZQ, "Se esperaba '{' para abrir el cuerpo del 'para'.");
        NodoAST.BloqueInstrucciones cuerpo = parsearBloqueInstrucciones();
        consumir(TipoToken.LLAVE_DER, "Se esperaba '}' para cerrar el cuerpo del 'para'.");

        return new NodoAST.Para(init, cond, incr, cuerpo, linea);
    }

    // ── mientras ─────────────────────────────────────────────────────────────
    /**
     * mientras → "mientras" "(" expresion ")" "{" bloque_instr "}"
     */
    private NodoAST.Mientras parsearMientras() {
        int linea = tokenActual().linea;
        consumir(TipoToken.MIENTRAS, "Se esperaba 'mientras'.");
        consumir(TipoToken.PARENTESIS_IZQ, "Se esperaba '(' después de 'mientras'.");
        NodoAST cond = parsearExpresion();
        consumir(TipoToken.PARENTESIS_DER, "Se esperaba ')' después de la condicion del 'mientras'.");
        consumir(TipoToken.LLAVE_IZQ, "Se esperaba '{' para abrir el cuerpo del 'mientras'.");
        NodoAST.BloqueInstrucciones cuerpo = parsearBloqueInstrucciones();
        consumir(TipoToken.LLAVE_DER, "Se esperaba '}' para cerrar el cuerpo del 'mientras'.");
        return new NodoAST.Mientras(cond, cuerpo, linea);
    }

    // ════════════════════════════════════════════════════════════════════════
    //  EXPRESIONES  (Pratt / precedencia descendente)
    // ════════════════════════════════════════════════════════════════════════

    // expresion → logica_o
    private NodoAST parsearExpresion() {
        return parsearLogicaO();
    }

    // logica_o → logica_y ( "||" logica_y )*
    private NodoAST parsearLogicaO() {
        NodoAST izq = parsearLogicaY();
        while (verificar(TipoToken.OR)) {
            Token op = tokenActual(); avanzar();
            NodoAST der = parsearLogicaY();
            izq = new NodoAST.ExpBinaria(izq, op.lexema, der, op.linea);
        }
        return izq;
    }

    // logica_y → igualdad ( "&&" igualdad )*
    private NodoAST parsearLogicaY() {
        NodoAST izq = parsearIgualdad();
        while (verificar(TipoToken.AND)) {
            Token op = tokenActual(); avanzar();
            NodoAST der = parsearIgualdad();
            izq = new NodoAST.ExpBinaria(izq, op.lexema, der, op.linea);
        }
        return izq;
    }

    // igualdad → relacion ( ( "==" | "!=" ) relacion )*
    private NodoAST parsearIgualdad() {
        NodoAST izq = parsearRelacion();
        while (verificar(TipoToken.IGUAL_IGUAL) || verificar(TipoToken.DIFERENTE)) {
            Token op = tokenActual(); avanzar();
            NodoAST der = parsearRelacion();
            izq = new NodoAST.ExpBinaria(izq, op.lexema, der, op.linea);
        }
        return izq;
    }

    // relacion → adicion ( ( "<" | ">" | ">=" | "<=" ) adicion )*
    // Nota: el Scanner no tiene >= ni <=, sólo > y <; los reconocemos
    // separados. Se deja extensible para futuros tokens.
    private NodoAST parsearRelacion() {
        NodoAST izq = parsearAdicion();
        while (verificar(TipoToken.MENOR) || verificar(TipoToken.MAYOR)) {
            Token op = tokenActual(); avanzar();
            // ¿viene un "=" pegado? (para >= y <=  que el scanner no emite aún)
            String lexemaOp = op.lexema;
            if (verificar(TipoToken.IGUAL)) {
                lexemaOp = lexemaOp + "=";
                avanzar();
            }
            NodoAST der = parsearAdicion();
            izq = new NodoAST.ExpBinaria(izq, lexemaOp, der, op.linea);
        }
        return izq;
    }

    // adicion → termino ( ( "+" | "-" ) termino )*
    private NodoAST parsearAdicion() {
        NodoAST izq = parsearTermino();
        while (verificar(TipoToken.MAS) || verificar(TipoToken.MENOS)) {
            Token op = tokenActual(); avanzar();
            NodoAST der = parsearTermino();
            izq = new NodoAST.ExpBinaria(izq, op.lexema, der, op.linea);
        }
        return izq;
    }

    // termino → unaria ( ( "*" | "/" ) unaria )*
    private NodoAST parsearTermino() {
        NodoAST izq = parsearUnaria();
        while (verificar(TipoToken.ESTRELLA) || verificar(TipoToken.DIAGONAL)) {
            Token op = tokenActual(); avanzar();
            NodoAST der = parsearUnaria();
            izq = new NodoAST.ExpBinaria(izq, op.lexema, der, op.linea);
        }
        return izq;
    }

    // unaria → "!" unaria | primaria
    private NodoAST parsearUnaria() {
        if (verificar(TipoToken.NEGACION) || verificar(TipoToken.MENOS)) {
            Token op = tokenActual(); avanzar();
            NodoAST operando = parsearUnaria();
            return new NodoAST.ExpUnaria(op.lexema, operando, op.linea);
        }
        return parsearPrimaria();
    }

    // primaria → NUMERO | CADENA | "verdadero" | "falso" | "nulo"
    //          | IDENTIFICADOR | "(" expresion ")"
    private NodoAST parsearPrimaria() {
        Token t = tokenActual();

        if (verificar(TipoToken.NUMERO)) {
            avanzar();
            return new NodoAST.Numero((Double) t.literal, t.linea);
        }
        if (verificar(TipoToken.CADENA)) {
            avanzar();
            return new NodoAST.Cadena((String) t.literal, t.linea);
        }
        if (verificar(TipoToken.VERDADERO)) {
            avanzar();
            return new NodoAST.Booleano(true, t.linea);
        }
        if (verificar(TipoToken.FALSO)) {
            avanzar();
            return new NodoAST.Booleano(false, t.linea);
        }
        if (verificar(TipoToken.NULO)) {
            avanzar();
            return new NodoAST.Nulo(t.linea);
        }
        if (verificar(TipoToken.IDENTIFICADOR)) {
            avanzar();
            return new NodoAST.Identificador(t.lexema, t.ref, t.linea);
        }
        if (verificar(TipoToken.PARENTESIS_IZQ)) {
            avanzar(); // consumir "("
            NodoAST expr = parsearExpresion();
            consumir(TipoToken.PARENTESIS_DER, "Se esperaba ')' para cerrar la expresion agrupada.");
            return expr;
        }

        // Si llegamos aquí, el token no inicia ninguna expresión válida
        throw error(t, "Se esperaba una expresion pero se encontro '" + t.lexema + "'.");
    }

    // ════════════════════════════════════════════════════════════════════════
    //  UTILIDADES DE NAVEGACIÓN Y ERROR
    // ════════════════════════════════════════════════════════════════════════

    /** ¿El token actual tiene el tipo indicado? (no consume) */
    private boolean verificar(TipoToken tipo) {
        // EOF puede verificarse directamente aunque esFin() sea true
        if (tipo == TipoToken.EOF) return esFin();
        return !esFin() && tokenActual().tipo == tipo;
    }

    /** Devuelve el token en la posición actual */
    private Token tokenActual() {
        return tokens.get(actual);
    }

    /** Avanza un token y devuelve el que acababa de ser el actual */
    private Token avanzar() {
        if (!esFin()) actual++;
        return tokens.get(actual - 1);
    }

    /** ¿Hemos llegado al EOF? */
    private boolean esFin() {
        return tokenActual().tipo == TipoToken.EOF;
    }

    /**
     * Consume el token actual si su tipo coincide; de lo contrario lanza error.
     *
     * @param tipo    tipo esperado
     * @param mensaje descripción del error si no coincide
     * @return el token consumido
     */
    private Token consumir(TipoToken tipo, String mensaje) {
        if (verificar(tipo)) return avanzar();
        throw error(tokenActual(), mensaje);
    }

    /**
     * Crea un ErrorSintactico con información del token problemático.
     * NO lo registra todavía; el llamador decide si lo lanza o maneja.
     */
    private ErrorSintactico error(Token token, String mensaje) {
        return new ErrorSintactico(token.linea, token, mensaje);
    }

    /**
     * Registra un error en la lista acumulada y lo imprime en stderr.
     */
    private void registrarError(ErrorSintactico e) {
        listaErrores.add(e);
        System.err.println(e);
    }

    /**
     * Recuperación en modo pánico.
     * Avanza hasta encontrar uno de los tokens de sincronización
     * (o hasta EOF) sin consumirlos.
     *
     * @param sincronizadores tipos de token en los que parar
     */
    private void sincronizar(TipoToken... sincronizadores) {
        Set<TipoToken> conjunto = new HashSet<>(Arrays.asList(sincronizadores));
        while (!esFin() && !conjunto.contains(tokenActual().tipo)) {
            avanzar();
        }
    }

    /**
     * Indica si el tipo de token corresponde a un tipo de dato del lenguaje.
     */
    private boolean esTipo(TipoToken tipo) {
        return tipo == TipoToken.ENTERO
            || tipo == TipoToken.FLOTANTE
            || tipo == TipoToken.CHAR
            || tipo == TipoToken.CAD
            || tipo == TipoToken.BOOL;
    }
}
