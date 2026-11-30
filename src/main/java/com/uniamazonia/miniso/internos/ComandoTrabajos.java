package com.uniamazonia.miniso.internos;

import com.uniamazonia.miniso.nucleo.ContextoShell;
import com.uniamazonia.miniso.procesos.BloqueControlProceso;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ComandoTrabajos implements ComandoInterno {

    @Override
    public String obtenerNombre() {
        return "jobs";
    }

    @Override
    public String obtenerDescripcion() {
        return "Lista los procesos lanzados en segundo plano y su estado actual.";
    }

    @Override
    public void ejecutar(String[] argumentos, ContextoShell contexto) {
        if (contexto == null) {
            return;
        }

        List<BloqueControlProceso> trabajos = new ArrayList<>(contexto.obtenerProcesos());
        if (trabajos.isEmpty()) {
            System.out.println("No hay procesos registrados en segundo plano.");
            return;
        }

        trabajos.sort(Comparator.comparing(BloqueControlProceso::obtenerTiempoInicio)
                .thenComparingLong(BloqueControlProceso::obtenerPid));

        System.out.printf("%-10s %-20s %s%n", "PID", "ESTADO", "COMANDO");
        for (BloqueControlProceso bloque : trabajos) {
            System.out.printf(
                    "%-10d %-20s %s%n",
                    bloque.obtenerPid(),
                    bloque.obtenerEstado(),
                    bloque.obtenerLineaComando()
            );
        }
    }
}
