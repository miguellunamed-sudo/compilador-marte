import java.util.ArrayList;
import java.util.List;

/**
 * GeneradorCodigoIntermedio.java
 * ──────────────────────────────────────────────────────────────────────────────
 * Recorre el AST y genera Código de Tres Direcciones (TAC) y Cuádruplos.
 */
public class GeneradorCodigoIntermedio {

    private final NodoAST.Programa raiz;
    private final List<String> codigoTAC;
    private final List<Cuadruplo> cuadruplos;
    private int contadorTemp = 1;
    private int contadorEtiquetas = 1;

    public static class Cuadruplo {
        public String op;
        public String arg1;
        public String arg2;
        public String resultado;

        public Cuadruplo(String op, String arg1, String arg2, String resultado) {
            this.op = op;
            this.arg1 = arg1;
            this.arg2 = arg2;
            this.resultado = resultado;
        }

        public Cuadruplo copiar() {
            return new Cuadruplo(op, arg1, arg2, resultado);
        }

        public String aTAC() {
            switch (op) {
                case "label":
                    return resultado + ":";
                case "goto":
                    return "goto " + resultado;
                case "if":
                    return "if " + arg1 + " goto " + resultado;
                case "=":
                    return resultado + " = " + arg1;
                case "param":
                    return "param " + arg1;
                case "call":
                    if (resultado != null)
                        return "call " + arg1 + ", " + arg2 + ", " + resultado;
                    return "call " + arg1 + ", " + arg2;
                default:
                    if (arg2 == null)
                        return resultado + " = " + op + arg1;
                    return resultado + " = " + arg1 + " " + op + " " + arg2;
            }
        }

        @Override
        public String toString() {
            return String.format("%-8s | %-12s | %-12s | %-12s",
                    op,
                    (arg1 != null ? arg1 : "-"),
                    (arg2 != null ? arg2 : "-"),
                    (resultado != null ? resultado : "-"));
        }
    }

    public GeneradorCodigoIntermedio(NodoAST.Programa raiz) {
        this.raiz = raiz;
        this.codigoTAC = new ArrayList<>();
        this.cuadruplos = new ArrayList<>();
    }

    public void generar() {
        visitarBloque(raiz.instrucciones);
    }

    public List<String> getCodigoTAC() {
        return codigoTAC;
    }

    public List<Cuadruplo> getCuadruplos() {
        return cuadruplos;
    }

    private String nuevoTemporal() {
        return "t" + (contadorTemp++);
    }

    private String nuevaEtiqueta() {
        return "L" + (contadorEtiquetas++);
    }

    private void emitirTAC(String instruccion) {
        codigoTAC.add(instruccion);
    }

    private void emitirCuadruplo(String op, String arg1, String arg2, String res) {
        cuadruplos.add(new Cuadruplo(op, arg1, arg2, res));
    }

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
        }
    }

    private void visitarBloque(NodoAST.BloqueInstrucciones bloque) {
        for (NodoAST sentencia : bloque.sentencias) {
            visitar(sentencia);
        }
    }

    private void visitarAsignacion(NodoAST.Asignacion nodo) {
        String valorExpr = generarExpresion(nodo.valor);
        emitirTAC(nodo.nombre + " = " + valorExpr);
        emitirCuadruplo("=", valorExpr, null, nodo.nombre);
    }

    private String generarExpresion(NodoAST nodo) {
        if (nodo instanceof NodoAST.Numero) {
            NodoAST.Numero num = (NodoAST.Numero) nodo;
            return (num.valor == Math.floor(num.valor) && !Double.isInfinite(num.valor))
                    ? String.valueOf((long) num.valor)
                    : String.valueOf(num.valor);
        } else if (nodo instanceof NodoAST.Identificador) {
            return ((NodoAST.Identificador) nodo).nombre;
        } else if (nodo instanceof NodoAST.Cadena) {
            return "\"" + ((NodoAST.Cadena) nodo).valor + "\"";
        } else if (nodo instanceof NodoAST.Booleano) {
            return String.valueOf(((NodoAST.Booleano) nodo).valor);
        } else if (nodo instanceof NodoAST.ExpBinaria) {
            return visitarExpBinaria((NodoAST.ExpBinaria) nodo);
        } else if (nodo instanceof NodoAST.ExpUnaria) {
            return visitarExpUnaria((NodoAST.ExpUnaria) nodo);
        }
        return "";
    }

    private String visitarExpBinaria(NodoAST.ExpBinaria nodo) {
        String izq = generarExpresion(nodo.izquierda);
        String der = generarExpresion(nodo.derecha);
        String temp = nuevoTemporal();
        emitirTAC(temp + " = " + izq + " " + nodo.operador + " " + der);
        emitirCuadruplo(nodo.operador, izq, der, temp);
        return temp;
    }

    private String visitarExpUnaria(NodoAST.ExpUnaria nodo) {
        String op = generarExpresion(nodo.operando);
        String temp = nuevoTemporal();
        emitirTAC(temp + " = " + nodo.operador + op);
        emitirCuadruplo(nodo.operador, op, null, temp);
        return temp;
    }

    private void visitarSi(NodoAST.Si nodo) {
        String etqVerdad = nuevaEtiqueta();
        String etqFalsedad = nuevaEtiqueta();
        String etqFin = nuevaEtiqueta();

        String cond = generarExpresion(nodo.condicion);
        emitirTAC("if " + cond + " goto " + etqVerdad);
        emitirCuadruplo("if", cond, null, etqVerdad);

        emitirTAC("goto " + etqFalsedad);
        emitirCuadruplo("goto", null, null, etqFalsedad);

        emitirTAC(etqVerdad + ":");
        emitirCuadruplo("label", null, null, etqVerdad);
        visitarBloque(nodo.bloqueSi);

        if (nodo.bloqueSino != null) {
            emitirTAC("goto " + etqFin);
            emitirCuadruplo("goto", null, null, etqFin);

            emitirTAC(etqFalsedad + ":");
            emitirCuadruplo("label", null, null, etqFalsedad);
            visitarBloque(nodo.bloqueSino);

            emitirTAC(etqFin + ":");
            emitirCuadruplo("label", null, null, etqFin);
        } else {
            emitirTAC(etqFalsedad + ":");
            emitirCuadruplo("label", null, null, etqFalsedad);
        }
    }

    private void visitarMientras(NodoAST.Mientras nodo) {
        String etqInicio = nuevaEtiqueta();
        String etqCuerpo = nuevaEtiqueta();
        String etqFin = nuevaEtiqueta();

        emitirTAC(etqInicio + ":");
        emitirCuadruplo("label", null, null, etqInicio);
        String cond = generarExpresion(nodo.condicion);
        emitirTAC("if " + cond + " goto " + etqCuerpo);
        emitirCuadruplo("if", cond, null, etqCuerpo);

        emitirTAC("goto " + etqFin);
        emitirCuadruplo("goto", null, null, etqFin);

        emitirTAC(etqCuerpo + ":");
        emitirCuadruplo("label", null, null, etqCuerpo);
        visitarBloque(nodo.cuerpo);
        emitirTAC("goto " + etqInicio);
        emitirCuadruplo("goto", null, null, etqInicio);

        emitirTAC(etqFin + ":");
        emitirCuadruplo("label", null, null, etqFin);
    }

    private void visitarPara(NodoAST.Para nodo) {
        visitar(nodo.inicializacion);
        String etqInicio = nuevaEtiqueta();
        String etqCuerpo = nuevaEtiqueta();
        String etqFin = nuevaEtiqueta();

        emitirTAC(etqInicio + ":");
        emitirCuadruplo("label", null, null, etqInicio);
        String cond = generarExpresion(nodo.condicion);
        emitirTAC("if " + cond + " goto " + etqCuerpo);
        emitirCuadruplo("if", cond, null, etqCuerpo);

        emitirTAC("goto " + etqFin);
        emitirCuadruplo("goto", null, null, etqFin);

        emitirTAC(etqCuerpo + ":");
        emitirCuadruplo("label", null, null, etqCuerpo);
        visitarBloque(nodo.cuerpo);
        visitar(nodo.incremento);
        emitirTAC("goto " + etqInicio);
        emitirCuadruplo("goto", null, null, etqInicio);

        emitirTAC(etqFin + ":");
        emitirCuadruplo("label", null, null, etqFin);
    }

    private void visitarImprimir(NodoAST.Imprimir nodo) {
        String val = generarExpresion(nodo.argumento);
        emitirTAC("param " + val);
        emitirTAC("call imprimir, 1");
        emitirCuadruplo("param", val, null, null);
        emitirCuadruplo("call", "imprimir", "1", null);
    }

    private void visitarLeer(NodoAST.Leer nodo) {
        emitirTAC("call leer, 0, " + nodo.nombre);
        emitirCuadruplo("call", "leer", "0", nodo.nombre);
    }

    public void imprimirResultados() {
        System.out.println("\n╔══════════════════════════════════════════════════════╗");
        System.out.println("║            CÓDIGO DE TRES DIRECCIONES (TAC)          ║");
        System.out.println("╠══════════════════════════════════════════════════════╣");
        for (String c : codigoTAC) {
            System.out.println("  " + c);
        }
        System.out.println("╚══════════════════════════════════════════════════════╝");

        System.out.println("\n╔══════════════════════════════════════════════════════╗");
        System.out.println("║                      CUÁDRUPLOS                      ║");
        System.out.println("╠══════════════════════════════════════════════════════╣");
        System.out.printf("  %-8s | %-12s | %-12s | %s%n", "OP", "ARG1", "ARG2", "RESULTADO");
        System.out.println("  " + "─".repeat(52));
        for (Cuadruplo q : cuadruplos) {
            System.out.println("  " + q);
        }
        System.out.println("╚══════════════════════════════════════════════════════╝");
    }
}