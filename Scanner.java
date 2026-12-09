import java.util.*;

/**
 * Scanner.java
 * ──────────────────────────────────────────────────────────────────────────────
 * Analizador léxico: convierte el texto fuente en una lista de Token.
 * Versión entregada por el equipo; se copia aquí para compilar junto
 * con el Parser.
 * ──────────────────────────────────────────────────────────────────────────────
 */
public class Scanner {
    private final String source;
    private final List<Token> tokens = new ArrayList<>();
    private int start = 0;
    private int current = 0;
    private int line = 1;
    // Iniciamos en 100 para que los identificadores no choquen con los IDs
    private int contadorIdentificadores = 100;
    private final Map<String, Integer> tablaSimbolosLocal = new HashMap<>();

    private static final Map<String, TipoToken> keywords;

    static {
        keywords = new HashMap<>();
        keywords.put("entero",    TipoToken.ENTERO);
        keywords.put("flotante",  TipoToken.FLOTANTE);
        keywords.put("char",      TipoToken.CHAR);
        keywords.put("cad",       TipoToken.CAD);
        keywords.put("bool",      TipoToken.BOOL);
        keywords.put("leer",      TipoToken.LEER);
        keywords.put("imprimir",  TipoToken.IMPRIMIR);
        keywords.put("si",        TipoToken.SI);
        keywords.put("sino",      TipoToken.SINO);
        keywords.put("para",      TipoToken.PARA);
        keywords.put("mientras",  TipoToken.MIENTRAS);
        keywords.put("verdadero", TipoToken.VERDADERO);
        keywords.put("falso",     TipoToken.FALSO);
        keywords.put("nulo",      TipoToken.NULO);
        keywords.put("retornar",  TipoToken.RETORNAR);
        keywords.put("declara",   TipoToken.DECLARA);
        keywords.put("inic",      TipoToken.INIC);
        keywords.put("fin",       TipoToken.FIN);
    }

    public Scanner(String source) { this.source = source; }

    public List<Token> scanTokens() {
        while (!isAtEnd()) { start = current; scanToken(); }
        tokens.add(new Token(TipoToken.EOF, "", null, line, TipoToken.EOF.id));
        return tokens;
    }

    /** Expone la tabla local de identificadores reconocidos por el lexer */
    public Map<String, Integer> getTablaSimbolosLocal() {
        return Collections.unmodifiableMap(tablaSimbolosLocal);
    }

    private void scanToken() {
        char c = advance();
        switch (c) {
            case '(': addToken(TipoToken.PARENTESIS_IZQ); break;
            case ')': addToken(TipoToken.PARENTESIS_DER); break;
            case '{': addToken(TipoToken.LLAVE_IZQ);      break;
            case '}': addToken(TipoToken.LLAVE_DER);      break;
            case ';': addToken(TipoToken.PUNTO_Y_COMA);   break;
            case '+': addToken(TipoToken.MAS);            break;
            case '-': addToken(TipoToken.MENOS);          break;
            case '*': addToken(TipoToken.ESTRELLA);       break;
            case '/':
                if (match('/')) while (peek() != '\n' && !isAtEnd()) advance();
                else addToken(TipoToken.DIAGONAL);
                break;
            case '|':
                if (peek() == '|' && peekNext() == '|') {
                    advance();
                    advance();
                    multilineComment();
                } else if (match('|')) {
                    addToken(TipoToken.OR);
                }
                break;
            case '!': addToken(match('=') ? TipoToken.DIFERENTE : TipoToken.NEGACION); break;
            case '=': addToken(match('=') ? TipoToken.IGUAL_IGUAL : TipoToken.IGUAL);  break;
            case '<': addToken(TipoToken.MENOR); break;
            case '>': addToken(TipoToken.MAYOR); break;
            case '&': if (match('&')) addToken(TipoToken.AND); break;
            case ' ': case '\r': case '\t': break;
            case '\n': line++; break;
            case '"': string(); break;
            default:
                if (isDigit(c)) number();
                else if (isAlpha(c)) identifier();
                else System.err.println("Linea " + line + ": Error, caracter no reconocido [" + c + "]");
                break;
        }
    }

    private void multilineComment() {
        while (!(peek() == '|' && peekNext() == '|' && peekNextNext() == '|') && !isAtEnd()) {
            if (peek() == '\n') line++;
            advance();
        }
        if (isAtEnd()) System.err.println("Linea " + line + ": Comentario multilinea no cerrado.");
        else { advance(); advance(); advance(); }
    }

    private void identifier() {
        while (isAlphaNumeric(peek())) advance();
        if (!isAtEnd() && !isValidDelimiter(peek())) {
            while (!isAtEnd() && !isValidDelimiter(peek())) advance();
            String badToken = source.substring(start, current);
            System.err.println("Linea " + line + ": Error lexico, identificador mal formado -> [" + badToken + "]");
            return;
        }
        String text = source.substring(start, current);
        TipoToken tipo = keywords.get(text);
        if (tipo == null) {
            tipo = TipoToken.IDENTIFICADOR;
            if (!tablaSimbolosLocal.containsKey(text)) tablaSimbolosLocal.put(text, contadorIdentificadores++);
            int idReferencia = tablaSimbolosLocal.get(text);
            tokens.add(new Token(tipo, text, null, line, idReferencia));
        } else {
            addToken(tipo);
        }
    }

    private void number() {
        while (isDigit(peek())) advance();
        if (peek() == '.' && isDigit(peekNext())) { advance(); while (isDigit(peek())) advance(); }
        if (!isAtEnd() && !isValidDelimiter(peek())) {
            while (!isAtEnd() && !isValidDelimiter(peek())) advance();
            String badToken = source.substring(start, current);
            System.err.println("Linea " + line + ": Error lexico, numero mal formado -> [" + badToken + "]");
            return;
        }
        addToken(TipoToken.NUMERO, Double.parseDouble(source.substring(start, current)));
    }

    private void string() {
        while (peek() != '"' && !isAtEnd()) { if (peek() == '\n') line++; advance(); }
        if (isAtEnd()) return;
        advance();
        addToken(TipoToken.CADENA, source.substring(start + 1, current - 1));
    }

    private boolean isValidDelimiter(char c) {
        return c == ' ' || c == '\r' || c == '\t' || c == '\n' ||
               c == '(' || c == ')' || c == '{' || c == '}' || c == ';' ||
               c == '+' || c == '-' || c == '*' || c == '/' || c == '|' ||
               c == '!' || c == '=' || c == '<' || c == '>' || c == '&' || c == '"';
    }

    private boolean isAtEnd()      { return current >= source.length(); }
    private char    advance()      { return source.charAt(current++); }
    private char    peek()         { return isAtEnd() ? '\0' : source.charAt(current); }
    private char    peekNext()     { return (current+1 >= source.length()) ? '\0' : source.charAt(current+1); }
    private char    peekNextNext() { return (current+2 >= source.length()) ? '\0' : source.charAt(current+2); }

    private boolean match(char expected) {
        if (isAtEnd() || source.charAt(current) != expected) return false;
        current++; return true;
    }

    private boolean isDigit(char c)        { return c >= '0' && c <= '9'; }
    private boolean isAlpha(char c)        { return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_'; }
    private boolean isAlphaNumeric(char c) { return isAlpha(c) || isDigit(c); }

    private void addToken(TipoToken tipo)              { addToken(tipo, null); }
    private void addToken(TipoToken tipo, Object lit)  {
        tokens.add(new Token(tipo, source.substring(start, current), lit, line, tipo.id));
    }
}
