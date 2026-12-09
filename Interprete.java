import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

/**
 * Interprete.java
 * ──────────────────────────────────────────────────────────────────────────────
 * Recorre el AST validado por el Analizador Semántico y EJECUTA el programa.
 * Mantiene un entorno de memoria (variables) y realiza operaciones I/O reales.
 */
public class Interprete {

    private final NodoAST.Programa raiz;
    // Memoria en tiempo de ejecución: mapea nombre de variable -> valor (Object)
    private final Map<String, Object> memoria = new HashMap<>();
    private final Scanner scannerConsola = new Scanner(System.in);

    public Interprete(NodoAST.Programa raiz) {
        this.raiz = raiz;
    }

    public void ejecutar() {
        System.out.println("\n============================================================");
        System.out.println("  EJECUCIÓN DEL PROGRAMA EN TIEMPO DE EJECUCIÓN (INTERPRETE)");
        System.out.println("============================================================\n");
        evaluar(raiz.instrucciones);
        System.out.println("\n============================================================");
        System.out.println("  [PROGRAMA FINALIZADO CON ÉXITO]");
        System.out.println("============================================================");
    }

    private Object evaluar(NodoAST nodo) {
        if (nodo == null) return null;

        if (nodo instanceof NodoAST.BloqueInstrucciones) {
            for (NodoAST sent : ((NodoAST.BloqueInstrucciones) nodo).sentencias) {
                evaluar(sent);
            }
        } else if (nodo instanceof NodoAST.Asignacion) {
            NodoAST.Asignacion asig = (NodoAST.Asignacion) nodo;
            Object valor = evaluar(asig.valor);
            memoria.put(asig.nombre, valor);
        } else if (nodo instanceof NodoAST.Imprimir) {
            NodoAST.Imprimir imp = (NodoAST.Imprimir) nodo;
            Object valor = evaluar(imp.argumento);
            System.out.println("[SALIDA]: " + valor);
        } else if (nodo instanceof NodoAST.Leer) {
            NodoAST.Leer leer = (NodoAST.Leer) nodo;
            System.out.print("[ENTRADA] Ingrese un valor para '" + leer.nombre + "': ");
            String entrada = scannerConsola.nextLine().trim();
            
            // Convertimos la entrada según el contenido
            Object valorConvertido = parsearEntrada(entrada);
            memoria.put(leer.nombre, valorConvertido);
        } else if (nodo instanceof NodoAST.Si) {
            NodoAST.Si si = (NodoAST.Si) nodo;
            Object cond = evaluar(si.condicion);
            if (Boolean.TRUE.equals(cond)) {
                evaluar(si.bloqueSi);
            } else if (si.bloqueSino != null) {
                evaluar(si.bloqueSino);
            }
        } else if (nodo instanceof NodoAST.Mientras) {
            NodoAST.Mientras m = (NodoAST.Mientras) nodo;
            while (Boolean.TRUE.equals(evaluar(m.condicion))) {
                evaluar(m.cuerpo);
            }
        } else if (nodo instanceof NodoAST.Para) {
            NodoAST.Para p = (NodoAST.Para) nodo;
            evaluar(p.inicializacion);
            while (Boolean.TRUE.equals(evaluar(p.condicion))) {
                evaluar(p.cuerpo);
                evaluar(p.incremento);
            }
        } else if (nodo instanceof NodoAST.ExpBinaria) {
            return evaluarExpBinaria((NodoAST.ExpBinaria) nodo);
        } else if (nodo instanceof NodoAST.ExpUnaria) {
            NodoAST.ExpUnaria un = (NodoAST.ExpUnaria) nodo;
            Object val = evaluar(un.operando);
            if (un.operador.equals("!")) {
                return !((Boolean) val);
            }else if (un.operador.equals("-")){
               if(val instanceof Number){
                  return -((Number) val). doubleValue();
               }
            }
        } else if (nodo instanceof NodoAST.Identificador) {
            NodoAST.Identificador id = (NodoAST.Identificador) nodo;
            return memoria.get(id.nombre);
        } else if (nodo instanceof NodoAST.Numero) {
            return ((NodoAST.Numero) nodo).valor;
        } else if (nodo instanceof NodoAST.Cadena) {
            return ((NodoAST.Cadena) nodo).valor;
        } else if (nodo instanceof NodoAST.Booleano) {
            return ((NodoAST.Booleano) nodo).valor;
        }

        return null;
    }

    private Object evaluarExpBinaria(NodoAST.ExpBinaria exp) {
        Object izq = evaluar(exp.izquierda);
        Object der = evaluar(exp.derecha);

        String op = exp.operador;

        // Operaciones numéricas
        if (izq instanceof Number && der instanceof Number) {
            double d1 = ((Number) izq).doubleValue();
            double d2 = ((Number) der).doubleValue();

            switch (op) {
                case "+": return d1 + d2;
                case "-": return d1 - d2;
                case "*": return d1 * d2;
                case "/": return d1 / d2;
                case ">": return d1 > d2;
                case "<": return d1 < d2;
                case ">=": return d1 >= d2;
                case "<=": return d1 <= d2;
                case "==": return d1 == d2;
                case "!=": return d1 != d2;
            }
        }

        // Operaciones lógicas
        if (izq instanceof Boolean && der instanceof Boolean) {
            boolean b1 = (Boolean) izq;
            boolean b2 = (Boolean) der;
            switch (op) {
                case "&&": return b1 && b2;
                case "||": return b1 || b2;
                case "==": return b1 == b2;
                case "!=": return b1 != b2;
            }
        }

        // Concatenación de cadenas
        if (op.equals("+") && (izq instanceof String || der instanceof String)) {
            return String.valueOf(izq) + String.valueOf(der);
        }

        return null;
    }

    private Object parsearEntrada(String entrada) {
        if (entrada.equalsIgnoreCase("verdadero")) return true;
        if (entrada.equalsIgnoreCase("falso")) return false;
        try {
            if (entrada.contains(".")) {
                return Double.parseDouble(entrada);
            } else {
                return (double) Long.parseLong(entrada);
            }
        } catch (NumberFormatException e) {
            return entrada; // Se trata como cadena
        }
    }
}