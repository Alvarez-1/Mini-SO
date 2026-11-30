package com.uniamazonia.miniso.nucleo;

import com.uniamazonia.miniso.analizador.AnalizadorComandos;
import com.uniamazonia.miniso.analizador.ExcepcionSintaxis;
import com.uniamazonia.miniso.analizador.NodoComando;
import com.uniamazonia.miniso.analizador.TuberiaComandos;
import com.uniamazonia.miniso.internos.ComandoInterno;
import com.uniamazonia.miniso.internos.RegistroComandos;
import com.uniamazonia.miniso.procesos.GestorProcesos;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class MotorShell {

    private final ContextoShell contexto;
    private final RegistroComandos registro;
    private final AnalizadorComandos analizador;
    private final GestorProcesos gestorProcesos;

    public MotorShell(ContextoShell contexto, RegistroComandos registro, GestorProcesos gestorProcesos) {
        this.contexto = contexto;
        this.registro = registro;
        this.analizador = new AnalizadorComandos();
        this.gestorProcesos = gestorProcesos;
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
            NodoComando nodo = nodos.get(0);
            ComandoInterno comando = registro.buscar(nodo.obtenerComando());
            if (comando != null) {
                ejecutarComandoInterno(comando, nodo);
                return;
            }
        }

        gestorProcesos.ejecutar(tuberia, linea, contexto);
    }

    private void ejecutarComandoInterno(ComandoInterno comando, NodoComando nodo) {
        String[] argumentos = nodo.obtenerArgumentos().toArray(new String[0]);
        try {
            comando.ejecutar(argumentos, contexto);
        } catch (Exception e) {
            System.out.println("Error al ejecutar el comando '" + comando.obtenerNombre() + "': " + e.getMessage());
        }
    }
}
