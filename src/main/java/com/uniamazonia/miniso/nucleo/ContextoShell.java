package com.uniamazonia.miniso.nucleo;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;

public class ContextoShell {

    private Path directorioActual;
    private boolean enEjecucion;

    public ContextoShell() {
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
}
