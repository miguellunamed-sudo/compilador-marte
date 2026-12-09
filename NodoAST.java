import java.util.List;
import java.util.ArrayList;

/**
 * NodoAST.java
 * ──────────────────────────────────────────────────────────────────────────────
 * Jerarquía de nodos que conforman el Árbol de Análisis Sintáctico (AST).
 *
 * Estructura general
 * ──────────────────
 *  NodoAST  (clase base abstracta)
 *  ├── Programa          declara … inic … fin
 *  ├── BloqueDeclaracion lista de declaraciones de variables
 *  ├── Declaracion       tipo + identificador + ";"
 *  ├── BloqueInstrucciones lista de sentencias
 *  ├── Asignacion        id = expresion ;
 *  ├── Imprimir          imprimir ( expresion ) ;
 *  ├── Leer              leer ( id ) ;
 *  ├── Retornar          retornar expresion ;
 *  ├── Si                si ( cond ) { … } [ sino { … } ]
 *  ├── Para              para ( init ; cond ; incr ) { … }
 *  ├── Mientras          mientras ( cond ) { … }
 *  ├── ExpBinaria        expr op expr
 *  ├── ExpUnaria         ! expr
 *  ├── Identificador     hoja: nombre de variable
 *  ├── Numero            hoja: literal numérico
 *  └── Cadena            hoja: literal de cadena
 * ──────────────────────────────────────────────────────────────────────────────
 */
public abstract class NodoAST {

    /** Línea del fuente donde se originó este nodo (útil para errores semánticos) */
    public int linea;

    /**
     * Imprime el nodo y sus hijos con sangría.
     * @param prefijo  cadena de indentación acumulada
     * @param esUltimo true si este nodo es el último hijo de su padre
     */
    public abstract void imprimir(String prefijo, boolean esUltimo);

    // ── Símbolo visual para el árbol ────────────────────────────────────────
    protected String rama(boolean esUltimo) {
        return esUltimo ? "└── " : "├── ";
    }
    protected String sangria(String prefijo, boolean esUltimo) {
        return prefijo + (esUltimo ? "    " : "│   ");
    }

    // ════════════════════════════════════════════════════════════════════════
    //  NODO RAÍZ
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Programa
     * Raíz del AST: declara … inic … fin
     */
    public static class Programa extends NodoAST {
        public final BloqueDeclaracion declaraciones;
        public final BloqueInstrucciones instrucciones;

        public Programa(BloqueDeclaracion declaraciones,
                        BloqueInstrucciones instrucciones, int linea) {
            this.declaraciones  = declaraciones;
            this.instrucciones  = instrucciones;
            this.linea          = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo) + "PROGRAMA");
            String nuevoPref = sangria(prefijo, esUltimo);
            declaraciones.imprimir(nuevoPref, false);
            instrucciones.imprimir(nuevoPref, true);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  DECLARACIONES
    // ════════════════════════════════════════════════════════════════════════

    /**
     * BloqueDeclaracion
     * Contiene la lista de declaraciones de variables entre `declara` … `inic`.
     */
    public static class BloqueDeclaracion extends NodoAST {
        public final List<Declaracion> lista;

        public BloqueDeclaracion(List<Declaracion> lista, int linea) {
            this.lista = lista;
            this.linea = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo) + "BLOQUE_DECLARACION");
            String nuevoPref = sangria(prefijo, esUltimo);
            for (int i = 0; i < lista.size(); i++) {
                lista.get(i).imprimir(nuevoPref, i == lista.size() - 1);
            }
        }
    }

    /**
     * Declaracion
     * tipo  identificador  ;
     * Ej.:  entero edad;
     */
    public static class Declaracion extends NodoAST {
        public final String tipo;
        public final String nombre;
        public final int    refId;   // referencia en tabla de símbolos

        public Declaracion(String tipo, String nombre, int refId, int linea) {
            this.tipo   = tipo;
            this.nombre = nombre;
            this.refId  = refId;
            this.linea  = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo)
                    + "DECLARACION  tipo=" + tipo
                    + "  id=" + nombre + "  ref=" + refId
                    + "  [línea " + linea + "]");
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  BLOQUE DE INSTRUCCIONES
    // ════════════════════════════════════════════════════════════════════════

    /**
     * BloqueInstrucciones
     * Lista de sentencias entre `inic` … `fin` (o dentro de { … }).
     */
    public static class BloqueInstrucciones extends NodoAST {
        public final List<NodoAST> sentencias;

        public BloqueInstrucciones(List<NodoAST> sentencias, int linea) {
            this.sentencias = sentencias;
            this.linea      = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo) + "BLOQUE_INSTRUCCIONES");
            String nuevoPref = sangria(prefijo, esUltimo);
            for (int i = 0; i < sentencias.size(); i++) {
                sentencias.get(i).imprimir(nuevoPref, i == sentencias.size() - 1);
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  SENTENCIAS
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Asignacion
     * identificador = expresion ;
     */
    public static class Asignacion extends NodoAST {
        public final String  nombre;
        public final int     refId;
        public final NodoAST valor;

        public Asignacion(String nombre, int refId, NodoAST valor, int linea) {
            this.nombre = nombre;
            this.refId  = refId;
            this.valor  = valor;
            this.linea  = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo)
                    + "ASIGNACION  " + nombre + " (ref=" + refId + ")"
                    + "  [linea " + linea + "]");
            valor.imprimir(sangria(prefijo, esUltimo), true);
        }
    }

    /**
     * Imprimir
     * imprimir ( expresion ) ;
     */
    public static class Imprimir extends NodoAST {
        public final NodoAST argumento;

        public Imprimir(NodoAST argumento, int linea) {
            this.argumento = argumento;
            this.linea     = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo)
                    + "IMPRIMIR  [linea " + linea + "]");
            argumento.imprimir(sangria(prefijo, esUltimo), true);
        }
    }

    /**
     * Leer
     * leer ( identificador ) ;
     */
    public static class Leer extends NodoAST {
        public final String nombre;
        public final int    refId;

        public Leer(String nombre, int refId, int linea) {
            this.nombre = nombre;
            this.refId  = refId;
            this.linea  = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo)
                    + "LEER  " + nombre + " (ref=" + refId + ")"
                    + "  [linea " + linea + "]");
        }
    }

    /**
     * Retornar
     * retornar expresion ;
     */
    public static class Retornar extends NodoAST {
        public final NodoAST valor;

        public Retornar(NodoAST valor, int linea) {
            this.valor = valor;
            this.linea = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo)
                    + "RETORNAR  [linea " + linea + "]");
            valor.imprimir(sangria(prefijo, esUltimo), true);
        }
    }

    /**
     * Si
     * si ( condicion ) { bloque } [ sino { bloque } ]
     */
    public static class Si extends NodoAST {
        public final NodoAST             condicion;
        public final BloqueInstrucciones bloqueSi;
        public final BloqueInstrucciones bloqueSino; // puede ser null

        public Si(NodoAST condicion,
                  BloqueInstrucciones bloqueSi,
                  BloqueInstrucciones bloqueSino,
                  int linea) {
            this.condicion  = condicion;
            this.bloqueSi   = bloqueSi;
            this.bloqueSino = bloqueSino;
            this.linea      = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo)
                    + "SI  [linea " + linea + "]");
            String np = sangria(prefijo, esUltimo);
            condicion.imprimir(np, false);
            if (bloqueSino == null) {
                bloqueSi.imprimir(np, true);
            } else {
                bloqueSi.imprimir(np, false);
                System.out.println(np + "├── SINO");
                bloqueSino.imprimir(np, true);
            }
        }
    }

    /**
     * Para
     * para ( asignacion ; condicion ; asignacion ) { bloque }
     */
    public static class Para extends NodoAST {
        public final NodoAST             inicializacion;
        public final NodoAST             condicion;
        public final NodoAST             incremento;
        public final BloqueInstrucciones cuerpo;

        public Para(NodoAST inicializacion,
                    NodoAST condicion,
                    NodoAST incremento,
                    BloqueInstrucciones cuerpo,
                    int linea) {
            this.inicializacion = inicializacion;
            this.condicion      = condicion;
            this.incremento     = incremento;
            this.cuerpo         = cuerpo;
            this.linea          = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo)
                    + "PARA  [linea " + linea + "]");
            String np = sangria(prefijo, esUltimo);
            System.out.println(np + "├── INICIALIZACION");
            inicializacion.imprimir(np + "│   ", true);
            System.out.println(np + "├── CONDICION");
            condicion.imprimir(np + "│   ", true);
            System.out.println(np + "├── INCREMENTO");
            incremento.imprimir(np + "│   ", true);
            cuerpo.imprimir(np, true);
        }
    }

    /**
     * Mientras
     * mientras ( condicion ) { bloque }
     */
    public static class Mientras extends NodoAST {
        public final NodoAST             condicion;
        public final BloqueInstrucciones cuerpo;

        public Mientras(NodoAST condicion, BloqueInstrucciones cuerpo, int linea) {
            this.condicion = condicion;
            this.cuerpo    = cuerpo;
            this.linea     = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo)
                    + "MIENTRAS  [linea " + linea + "]");
            String np = sangria(prefijo, esUltimo);
            condicion.imprimir(np, false);
            cuerpo.imprimir(np, true);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  EXPRESIONES
    // ════════════════════════════════════════════════════════════════════════

    /**
     * ExpBinaria
     * expresion  operador  expresion
     * Cubre: aritmética, relacional y lógica.
     */
    public static class ExpBinaria extends NodoAST {
        public final NodoAST izquierda;
        public final String  operador;
        public final NodoAST derecha;

        public ExpBinaria(NodoAST izquierda, String operador, NodoAST derecha, int linea) {
            this.izquierda = izquierda;
            this.operador  = operador;
            this.derecha   = derecha;
            this.linea     = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo)
                    + "EXP_BINARIA  op='" + operador + "'  [linea " + linea + "]");
            String np = sangria(prefijo, esUltimo);
            izquierda.imprimir(np, false);
            derecha.imprimir(np, true);
        }
    }

    /**
     * ExpUnaria
     * ! expresion
     */
    public static class ExpUnaria extends NodoAST {
        public final String  operador;
        public final NodoAST operando;

        public ExpUnaria(String operador, NodoAST operando, int linea) {
            this.operador = operador;
            this.operando = operando;
            this.linea    = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo)
                    + "EXP_UNARIA  op='" + operador + "'  [linea " + linea + "]");
            operando.imprimir(sangria(prefijo, esUltimo), true);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  HOJAS (literales e identificadores)
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Identificador
     * Hoja que representa el uso de una variable.
     */
    public static class Identificador extends NodoAST {
        public final String nombre;
        public final int    refId;

        public Identificador(String nombre, int refId, int linea) {
            this.nombre = nombre;
            this.refId  = refId;
            this.linea  = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo)
                    + "ID  '" + nombre + "'  (ref=" + refId + ")"
                    + "  [linea " + linea + "]");
        }
    }

    /**
     * Numero
     * Hoja que representa un literal numérico (entero o flotante).
     */
    public static class Numero extends NodoAST {
        public final double valor;

        public Numero(double valor, int linea) {
            this.valor = valor;
            this.linea = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            // Si el valor es entero, lo mostramos sin decimales
            String rep = (valor == Math.floor(valor) && !Double.isInfinite(valor))
                    ? String.valueOf((long) valor)
                    : String.valueOf(valor);
            System.out.println(prefijo + rama(esUltimo)
                    + "NUM  " + rep + "  [linea " + linea + "]");
        }
    }

    /**
     * Cadena
     * Hoja que representa un literal de cadena de caracteres.
     */
    public static class Cadena extends NodoAST {
        public final String valor;

        public Cadena(String valor, int linea) {
            this.valor = valor;
            this.linea = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo)
                    + "STR  \"" + valor + "\"  [linea " + linea + "]");
        }
    }

    /**
     * Booleano
     * Hoja que representa las palabras reservadas `verdadero` o `falso`.
     */
    public static class Booleano extends NodoAST {
        public final boolean valor;

        public Booleano(boolean valor, int linea) {
            this.valor = valor;
            this.linea = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo)
                    + "BOOL  " + (valor ? "verdadero" : "falso")
                    + "  [linea " + linea + "]");
        }
    }

    /**
     * Nulo
     * Hoja que representa la palabra reservada `nulo`.
     */
    public static class Nulo extends NodoAST {
        public Nulo(int linea) {
            this.linea = linea;
        }

        @Override
        public void imprimir(String prefijo, boolean esUltimo) {
            System.out.println(prefijo + rama(esUltimo)
                    + "NULO  [linea " + linea + "]");
        }
    }
}
