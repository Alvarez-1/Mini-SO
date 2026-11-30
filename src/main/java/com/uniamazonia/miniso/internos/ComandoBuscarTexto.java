package com.uniamazonia.miniso.internos;

import com.uniamazonia.miniso.analizador.ExcepcionSintaxis;
import com.uniamazonia.miniso.nucleo.ContextoShell;
import com.uniamazonia.miniso.seguridad.ValidadorSeguridad;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

public class ComandoBuscarTexto implements ComandoInterno {

    private static final int TAMANO_MUESTRA_BINARIO = 1024;

    @Override
    public String obtenerNombre() {
        return "buscar_texto";
    }

    @Override
    public String obtenerDescripcion() {
        return "Busca un patron en archivos de texto de forma concurrente. Uso: buscar_texto <patron> [ruta].";
    }

    @Override
    public void ejecutar(String[] argumentos, ContextoShell contexto) {
        if (contexto == null) {
            return;
        }
        if (argumentos == null || argumentos.length == 0 || argumentos.length > 2 || argumentos[0].isEmpty()) {
            System.out.println("Uso: buscar_texto <patron> [ruta_opcional]");
            return;
        }

        String patron = argumentos[0];
        Path rutaObjetivo = resolverRutaObjetivo(argumentos, contexto);
        if (rutaObjetivo == null) {
            return;
        }

        long tiempoInicioNs = System.nanoTime();
        List<Path> archivosCandidatos = recolectarArchivos(rutaObjetivo);

        if (archivosCandidatos.isEmpty()) {
            long duracionMs = (System.nanoTime() - tiempoInicioNs) / 1_000_000L;
            imprimirResumen(0, 0, duracionMs);
            return;
        }

        Path rutaBase = Files.isDirectory(rutaObjetivo) ? rutaObjetivo : rutaObjetivo.getParent();
        ejecutarBusquedaConcurrente(patron, rutaBase, archivosCandidatos, tiempoInicioNs);
    }

    private Path resolverRutaObjetivo(String[] argumentos, ContextoShell contexto) {
        if (argumentos.length < 2 || argumentos[1].isBlank()) {
            return contexto.obtenerDirectorioActual();
        }

        String rutaTexto = argumentos[1].trim();
        try {
            ValidadorSeguridad.validarNombreArchivo(rutaTexto);
            Path rutaIngresada = Paths.get(rutaTexto);
            Path rutaResuelta = rutaIngresada.isAbsolute()
                    ? rutaIngresada.normalize()
                    : contexto.obtenerDirectorioActual().resolve(rutaIngresada).normalize();

            if (!Files.exists(rutaResuelta)) {
                System.out.println("La ruta especificada no existe: " + rutaResuelta);
                return null;
            }
            return rutaResuelta;
        } catch (ExcepcionSintaxis e) {
            System.out.println("Ruta invalida: " + e.getMessage());
            return null;
        } catch (InvalidPathException e) {
            System.out.println("Ruta invalida: " + e.getInput());
            return null;
        } catch (SecurityException e) {
            System.out.println("Permiso denegado para acceder a la ruta: " + rutaTexto);
            return null;
        }
    }

    private List<Path> recolectarArchivos(Path rutaObjetivo) {
        List<Path> archivos = new ArrayList<>();
        try {
            Files.walkFileTree(rutaObjetivo, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes atributos) {
                    if (!dir.equals(rutaObjetivo) && esCarpetaOculta(dir)) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path archivo, BasicFileAttributes atributos) {
                    if (atributos.isRegularFile() && !esArchivoOcultoPorNombre(archivo)) {
                        archivos.add(archivo);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path archivo, IOException excepcion) {
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException | SecurityException e) {
            System.out.println("Error al recorrer la ruta de busqueda: " + e.getMessage());
        }
        return archivos;
    }

    private boolean esCarpetaOculta(Path directorio) {
        if (esArchivoOcultoPorNombre(directorio)) {
            return true;
        }
        try {
            return Files.isHidden(directorio);
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    private boolean esArchivoOcultoPorNombre(Path ruta) {
        Path nombre = ruta.getFileName();
        return nombre != null && nombre.toString().startsWith(".");
    }

    private void ejecutarBusquedaConcurrente(
            String patron,
            Path rutaBase,
            List<Path> archivos,
            long tiempoInicioNs) {
        int numeroHilos = Math.max(1, Runtime.getRuntime().availableProcessors());
        ExecutorService ejecutor = Executors.newFixedThreadPool(numeroHilos);
        ReentrantLock cerrojoSalida = new ReentrantLock();
        AtomicInteger archivosAnalizados = new AtomicInteger(0);
        AtomicInteger coincidencias = new AtomicInteger(0);

        for (Path archivo : archivos) {
            ejecutor.submit(() -> analizarArchivo(
                    archivo,
                    rutaBase,
                    patron,
                    cerrojoSalida,
                    archivosAnalizados,
                    coincidencias
            ));
        }

        esperarFinalizacionPool(ejecutor);

        long duracionMs = (System.nanoTime() - tiempoInicioNs) / 1_000_000L;
        imprimirResumen(archivosAnalizados.get(), coincidencias.get(), duracionMs);
    }

    private void analizarArchivo(
            Path archivo,
            Path rutaBase,
            String patron,
            ReentrantLock cerrojoSalida,
            AtomicInteger archivosAnalizados,
            AtomicInteger coincidencias) {
        if (esProbableBinario(archivo)) {
            return;
        }

        String rutaRelativa = obtenerRutaRelativa(rutaBase, archivo);

        try (BufferedReader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            archivosAnalizados.incrementAndGet();
            String linea;
            int numeroLinea = 0;

            while ((linea = lector.readLine()) != null) {
                numeroLinea++;
                if (linea.indexOf('\0') >= 0) {
                    return;
                }
                if (linea.contains(patron)) {
                    coincidencias.incrementAndGet();
                    imprimirCoincidencia(cerrojoSalida, rutaRelativa, numeroLinea, linea);
                }
            }
        } catch (AccessDeniedException | CharacterCodingException | SecurityException ignored) {
        } catch (IOException ignored) {
        }
    }

    private boolean esProbableBinario(Path archivo) {
        try (var flujo = Files.newInputStream(archivo)) {
            byte[] muestra = flujo.readNBytes(TAMANO_MUESTRA_BINARIO);
            for (byte b : muestra) {
                if (b == 0) {
                    return true;
                }
            }
            return false;
        } catch (IOException | SecurityException e) {
            return true;
        }
    }

    private String obtenerRutaRelativa(Path rutaBase, Path archivo) {
        if (rutaBase == null) {
            return archivo.toString();
        }
        try {
            return rutaBase.relativize(archivo).toString();
        } catch (IllegalArgumentException e) {
            return archivo.toString();
        }
    }

    private void imprimirCoincidencia(
            ReentrantLock cerrojoSalida,
            String rutaRelativa,
            int numeroLinea,
            String contenido) {
        String nombreHilo = Thread.currentThread().getName();
        cerrojoSalida.lock();
        try {
            System.out.printf(
                    "[Hilo: %s | Archivo: %s | Linea %d]: %s%n",
                    nombreHilo,
                    rutaRelativa,
                    numeroLinea,
                    contenido
            );
        } finally {
            cerrojoSalida.unlock();
        }
    }

    private void esperarFinalizacionPool(ExecutorService ejecutor) {
        ejecutor.shutdown();
        try {
            if (!ejecutor.awaitTermination(5, TimeUnit.MINUTES)) {
                ejecutor.shutdownNow();
                System.out.println("La busqueda excedio el tiempo limite y fue detenida.");
            }
        } catch (InterruptedException e) {
            ejecutor.shutdownNow();
            Thread.currentThread().interrupt();
            System.out.println("Busqueda interrumpida de forma controlada.");
        }
    }

    private void imprimirResumen(int archivosAnalizados, int coincidencias, long duracionMs) {
        System.out.println("Resumen de busqueda:");
        System.out.println("  Archivos analizados: " + archivosAnalizados);
        System.out.println("  Coincidencias encontradas: " + coincidencias);
        System.out.println("  Tiempo transcurrido: " + duracionMs + " ms");
    }
}
