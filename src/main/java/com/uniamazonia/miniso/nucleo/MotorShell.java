package com.uniamazonia.miniso.nucleo;

import com.uniamazonia.miniso.analizador.AnalizadorComandos;
import com.uniamazonia.miniso.analizador.ExcepcionSintaxis;
import com.uniamazonia.miniso.analizador.NodoComando;
import com.uniamazonia.miniso.analizador.TuberiaComandos;
import com.uniamazonia.miniso.internos.ComandoInterno;
import com.uniamazonia.miniso.internos.RegistroComandos;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class MotorShell {

    private final ContextoShell contexto;
    private final RegistroComandos registro;
    private final AnalizadorComandos analizador;

    public MotorShell(ContextoShell contexto, RegistroComandos registro) {
        this.contexto = contexto;
        this.registro = registro;
        this.analizador = new AnalizadorComandos();
    }

    public void iniciar() {
        try (Scanner lector = new Scanner(System.in)) {
            while (contexto.estaEnEjecucion()) {
                System.out.print("mini-so [" + contexto.obtenerDirectorioActual() + "]> ");
                System.out.flush();

                if (!lector.hasNextLine()) {
                    contexto.detener();
                    break;
                }

                String linea = lector.nextLine();
                procesarLinea(linea);
            }
        } catch (NoSuchElementException | IllegalStateException e) {
            System.out.println("Entrada finalizada de forma controlada.");
            contexto.detener();
        }
    }

    private void procesarLinea(String linea) {
        if (linea == null || linea.isBlank()) {
            return;
        }

        TuberiaComandos tuberia;
        try {
            tuberia = analizador.analizar(linea);
        } catch (ExcepcionSintaxis e) {
            System.out.println("Error de sintaxis: " + e.getMessage());
            return;
        }

        List<NodoComando> nodos = tuberia.obtenerNodos();
        if (nodos.isEmpty()) {
            return;
        }

        if (tuberia.esComandoSimple()) {
            ejecutarComandoSimple(nodos.get(0));
            return;
        }

        mostrarDesgloseTuberia(tuberia);
    }

    private void ejecutarComandoSimple(NodoComando nodo) {
        String nombreComando = nodo.obtenerComando();
        String[] argumentos = nodo.obtenerArgumentos().toArray(new String[0]);

        ComandoInterno comando = registro.buscar(nombreComando);
        if (comando == null) {
            System.out.println("Comando no reconocido: " + nombreComando);
            return;
        }

        try {
            comando.ejecutar(argumentos, contexto);
        } catch (Exception e) {
            System.out.println("Error al ejecutar el comando '" + nombreComando + "': " + e.getMessage());
        }
    }

    private void mostrarDesgloseTuberia(TuberiaComandos tuberia) {
        List<NodoComando> nodos = tuberia.obtenerNodos();
        System.out.println("Desglose de instruccion analizada:");
        System.out.println("  Total de nodos: " + nodos.size());
        System.out.println("  Segundo plano: " + (tuberia.esSegundoPlano() ? "Si" : "No"));

        for (int i = 0; i < nodos.size(); i++) {
            NodoComando nodo = nodos.get(i);
            System.out.println("  Nodo " + (i + 1) + ":");
            System.out.println("    Comando: " + nodo.obtenerComando());
            System.out.println("    Argumentos: " + nodo.obtenerArgumentos());
            System.out.println("    Entrada (<): " + valorOCadenaVacia(nodo.obtenerArchivoEntrada()));
            System.out.println("    Salida (" + (nodo.esAnexarSalida() ? ">>" : ">") + "): "
                    + valorOCadenaVacia(nodo.obtenerArchivoSalida()));
        }
    }

    private String valorOCadenaVacia(String valor) {
        return valor == null ? "Ninguno" : valor;
    }
}
