package com.uniamazonia.miniso.internos;

import com.uniamazonia.miniso.nucleo.ContextoShell;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;

public class ComandoNavegacion implements ComandoInterno {

    private enum TipoComando {
        PWD("pwd", "Muestra la ruta del directorio de trabajo actual."),
        CD("cd", "Cambia el directorio de trabajo actual."),
        CLEAR("clear", "Limpia el contenido visible de la consola."),
        HELP("help", "Muestra la lista de comandos internos disponibles."),
        EXIT("exit", "Finaliza la ejecucion de la shell.");

        private final String nombre;
        private final String descripcion;

        TipoComando(String nombre, String descripcion) {
            this.nombre = nombre;
            this.descripcion = descripcion;
        }
    }

    private final TipoComando tipo;
    private final RegistroComandos registro;

    private ComandoNavegacion(TipoComando tipo, RegistroComandos registro) {
        this.tipo = tipo;
        this.registro = registro;
    }

    public static void registrarTodos(RegistroComandos registro) {
        if (registro == null) {
            return;
        }
        for (TipoComando tipo : TipoComando.values()) {
            registro.registrar(new ComandoNavegacion(tipo, registro));
        }
    }

    @Override
    public String obtenerNombre() {
        return tipo.nombre;
    }

    @Override
    public String obtenerDescripcion() {
        return tipo.descripcion;
    }

    @Override
    public void ejecutar(String[] argumentos, ContextoShell contexto) {
        switch (tipo) {
            case PWD -> ejecutarPwd(contexto);
            case CD -> ejecutarCd(argumentos, contexto);
            case CLEAR -> ejecutarClear();
            case HELP -> ejecutarHelp();
            case EXIT -> ejecutarExit(contexto);
        }
    }

    private void ejecutarPwd(ContextoShell contexto) {
        System.out.println(contexto.obtenerDirectorioActual());
    }

    private void ejecutarCd(String[] argumentos, ContextoShell contexto) {
        try {
            Path destino = resolverRutaDestino(argumentos, contexto.obtenerDirectorioActual());
            if (destino == null) {
                System.out.println("No se pudo determinar el directorio de destino.");
                return;
            }
            if (!Files.exists(destino)) {
                System.out.println("La ruta no existe: " + destino);
                return;
            }
            if (!Files.isDirectory(destino)) {
                System.out.println("La ruta no corresponde a un directorio: " + destino);
                return;
            }
            if (!contexto.actualizarDirectorioActual(destino)) {
                System.out.println("No fue posible acceder al directorio: " + destino);
            }
        } catch (InvalidPathException e) {
            System.out.println("Ruta invalida: " + e.getInput());
        } catch (SecurityException e) {
            System.out.println("Permiso denegado para acceder a la ruta solicitada.");
        }
    }

    private Path resolverRutaDestino(String[] argumentos, Path directorioActual) {
        if (argumentos == null || argumentos.length == 0 || argumentos[0].isBlank()) {
            return obtenerDirectorioUsuario();
        }

        String entrada = argumentos[0].trim();
        if ("~".equals(entrada)) {
            return obtenerDirectorioUsuario();
        }

        if (entrada.startsWith("~/") || entrada.startsWith("~\\")) {
            Path hogar = obtenerDirectorioUsuario();
            if (hogar == null) {
                return null;
            }
            String subruta = entrada.substring(2);
            return hogar.resolve(subruta).normalize();
        }

        Path rutaEntrada = Paths.get(entrada);
        if (rutaEntrada.isAbsolute()) {
            return rutaEntrada.normalize();
        }
        return directorioActual.resolve(rutaEntrada).normalize();
    }

    private Path obtenerDirectorioUsuario() {
        String rutaHogar = System.getProperty("user.home");
        if (rutaHogar == null || rutaHogar.isBlank()) {
            return null;
        }
        return Paths.get(rutaHogar).toAbsolutePath().normalize();
    }

    private void ejecutarClear() {
        try {
            new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
        } catch (IOException | SecurityException e) {
            System.out.print("\033[H\033[2J");
            System.out.flush();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void ejecutarHelp() {
        System.out.println("Comandos disponibles:");
        for (ComandoInterno comando : registro.obtenerTodos()) {
            System.out.printf("  %-10s %s%n", comando.obtenerNombre(), comando.obtenerDescripcion());
        }
    }

    private void ejecutarExit(ContextoShell contexto) {
        System.out.println("Cerrando mini-so.");
        contexto.detener();
    }
}
