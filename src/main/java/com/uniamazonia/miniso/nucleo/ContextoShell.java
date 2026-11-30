package com.uniamazonia.miniso.nucleo;

import com.uniamazonia.miniso.procesos.BloqueControlProceso;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ContextoShell {

    private final Map<Long, BloqueControlProceso> procesos;
    private Path directorioActual;
    private boolean enEjecucion;

    public ContextoShell() {
        this.procesos = new ConcurrentHashMap<>();
        this.directorioActual = resolverDirectorioInicial();
        this.enEjecucion = true;
    }

    private Path resolverDirectorioInicial() {
        try {
            String rutaUsuario = System.getProperty("user.dir");
            if (rutaUsuario != null && !rutaUsuario.isBlank()) {
                return Paths.get(rutaUsuario).toAbsolutePath().normalize();
            }
        } catch (InvalidPathException | SecurityException ignored) {
        }
        return Paths.get("").toAbsolutePath().normalize();
    }

    public Path obtenerDirectorioActual() {
        return directorioActual;
    }

    public boolean actualizarDirectorioActual(Path nuevaRuta) {
        if (nuevaRuta == null) {
            return false;
        }
        try {
            Path rutaNormalizada = nuevaRuta.toAbsolutePath().normalize();
            if (!Files.exists(rutaNormalizada) || !Files.isDirectory(rutaNormalizada)) {
                return false;
            }
            this.directorioActual = rutaNormalizada;
            return true;
        } catch (SecurityException | InvalidPathException e) {
            return false;
        }
    }

    public boolean estaEnEjecucion() {
        return enEjecucion;
    }

    public void detener() {
        this.enEjecucion = false;
    }

    public void registrarProceso(BloqueControlProceso bloque) {
        if (bloque != null) {
            procesos.put(bloque.obtenerPid(), bloque);
        }
    }

    public BloqueControlProceso obtenerProceso(long pid) {
        return procesos.get(pid);
    }

    public Collection<BloqueControlProceso> obtenerProcesos() {
        return List.copyOf(procesos.values());
    }

    public int limpiarProcesosTerminados() {
        int eliminados = 0;
        for (Map.Entry<Long, BloqueControlProceso> entrada : procesos.entrySet()) {
            Process proceso = entrada.getValue().obtenerProceso();
            if (proceso != null && !proceso.isAlive()) {
                if (procesos.remove(entrada.getKey(), entrada.getValue())) {
                    eliminados++;
                }
            }
        }
        return eliminados;
    }

    public void detenerTodosLosProcesos() {
        for (BloqueControlProceso bloque : procesos.values()) {
            Process proceso = bloque.obtenerProceso();
            if (proceso == null || !proceso.isAlive()) {
                continue;
            }
            try {
                proceso.descendants().forEach(descendiente -> {
                    try {
                        descendiente.destroyForcibly();
                    } catch (SecurityException | UnsupportedOperationException ignored) {
                    }
                });
                proceso.destroyForcibly();
            } catch (SecurityException | UnsupportedOperationException ignored) {
            }
        }
    }
}
