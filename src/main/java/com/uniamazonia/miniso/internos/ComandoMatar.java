package com.uniamazonia.miniso.internos;

import com.uniamazonia.miniso.nucleo.ContextoShell;
import com.uniamazonia.miniso.procesos.BloqueControlProceso;
import java.util.List;
import java.util.Optional;

public class ComandoMatar implements ComandoInterno {

    @Override
    public String obtenerNombre() {
        return "kill";
    }

    @Override
    public String obtenerDescripcion() {
        return "Finaliza un proceso activo por su PID. Uso: kill [-f] <pid>.";
    }

    @Override
    public void ejecutar(String[] argumentos, ContextoShell contexto) {
        if (argumentos == null || argumentos.length == 0 || argumentos.length > 2) {
            System.out.println("Uso: kill [-f] <pid>");
            return;
        }

        boolean forzar = false;
        String textoPid = null;

        for (String argumento : argumentos) {
            if ("-f".equals(argumento)) {
                if (forzar) {
                    System.out.println("Uso: kill [-f] <pid>");
                    return;
                }
                forzar = true;
            } else if (textoPid == null) {
                textoPid = argumento;
            } else {
                System.out.println("Uso: kill [-f] <pid>");
                return;
            }
        }

        if (textoPid == null || textoPid.isBlank()) {
            System.out.println("Uso: kill [-f] <pid>");
            return;
        }

        long pid = analizarPid(textoPid);
        if (pid <= 0) {
            System.out.println("PID invalido: " + textoPid);
            return;
        }

        terminarProceso(pid, forzar, contexto);
    }

    private long analizarPid(String textoPid) {
        try {
            return Long.parseLong(textoPid.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void terminarProceso(long pid, boolean forzar, ContextoShell contexto) {
        Optional<ProcessHandle> manejador = buscarManejador(pid, contexto);
        if (manejador.isEmpty()) {
            System.out.println("No se encontro ningun proceso con PID " + pid + ".");
            return;
        }

        ProcessHandle procesoObjetivo = manejador.get();
        if (!procesoObjetivo.isAlive()) {
            System.out.println("El proceso con PID " + pid + " ya ha finalizado.");
            return;
        }

        try {
            List<ProcessHandle> descendientes = procesoObjetivo.descendants().toList();
            for (ProcessHandle descendiente : descendientes) {
                aplicarSenal(descendiente, forzar);
            }

            boolean exito = aplicarSenal(procesoObjetivo, forzar);
            if (exito || !procesoObjetivo.isAlive()) {
                String modo = forzar ? "finalizado forzadamente" : "terminado";
                System.out.println("Proceso " + pid + " " + modo + ".");
            } else {
                System.out.println("No fue posible finalizar el proceso " + pid + ".");
            }
        } catch (SecurityException | UnsupportedOperationException e) {
            System.out.println("No se pudo finalizar el proceso " + pid + ": " + e.getMessage());
        }
    }

    private Optional<ProcessHandle> buscarManejador(long pid, ContextoShell contexto) {
        if (contexto != null) {
            BloqueControlProceso bloque = contexto.obtenerProceso(pid);
            if (bloque != null && bloque.obtenerProceso() != null) {
                return Optional.of(bloque.obtenerProceso().toHandle());
            }
        }
        try {
            return ProcessHandle.of(pid);
        } catch (SecurityException | UnsupportedOperationException e) {
            return Optional.empty();
        }
    }

    private boolean aplicarSenal(ProcessHandle manejador, boolean forzar) {
        try {
            return forzar ? manejador.destroyForcibly() : manejador.destroy();
        } catch (SecurityException | UnsupportedOperationException e) {
            return false;
        }
    }
}
