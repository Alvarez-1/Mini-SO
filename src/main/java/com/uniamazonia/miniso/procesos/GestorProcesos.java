package com.uniamazonia.miniso.procesos;

import com.uniamazonia.miniso.analizador.NodoComando;
import com.uniamazonia.miniso.analizador.TuberiaComandos;
import com.uniamazonia.miniso.nucleo.ContextoShell;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.IllegalCharsetNameException;
import java.nio.charset.StandardCharsets;
import java.nio.charset.UnsupportedCharsetException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class GestorProcesos {

    private static final Set<String> COMANDOS_INTRINSECOS_WINDOWS = Set.of(
            "dir", "echo", "type", "copy", "move", "del",
            "mkdir", "rmdir", "ver", "vol", "date", "time"
    );

    public void ejecutar(TuberiaComandos tuberia, String lineaOriginal, ContextoShell contexto) {
        if (tuberia == null || tuberia.obtenerNodos().isEmpty() || contexto == null) {
            return;
        }

        List<NodoComando> nodos = tuberia.obtenerNodos();
        boolean segundoPlano = tuberia.esSegundoPlano();
        List<ProcessBuilder> constructores = new ArrayList<>(nodos.size());

        try {
            for (int i = 0; i < nodos.size(); i++) {
                ProcessBuilder constructor = prepararConstructor(nodos.get(i), i == 0, segundoPlano, contexto);
                constructores.add(constructor);
            }
        } catch (IllegalArgumentException | SecurityException e) {
            System.out.println("Error al preparar la ejecucion: " + e.getMessage());
            return;
        }

        List<Process> procesos = iniciarProcesos(constructores);
        if (procesos.isEmpty()) {
            return;
        }

        if (segundoPlano && nodos.get(0).obtenerArchivoEntrada() == null) {
            cerrarFlujoSilenciosamente(procesos.get(0).getOutputStream());
        }

        List<Thread> hilosConsumidores = conectarFlujos(nodos, procesos);

        if (segundoPlano) {
            Process procesoPrincipal = procesos.get(procesos.size() - 1);
            BloqueControlProceso bloque = new BloqueControlProceso(procesoPrincipal, lineaOriginal.trim(), true);
            contexto.registrarProceso(bloque);
            System.out.println("[" + bloque.obtenerPid() + "] Ejecutando en segundo plano");
            return;
        }

        esperarFinalizacion(procesos, hilosConsumidores);
    }

    private ProcessBuilder prepararConstructor(
            NodoComando nodo,
            boolean esPrimero,
            boolean segundoPlano,
            ContextoShell contexto) {
        List<String> comandoCompleto = construirListaComando(nodo);
        Path directorioActual = contexto.obtenerDirectorioActual();

        ProcessBuilder constructor = new ProcessBuilder(comandoCompleto);
        constructor.directory(directorioActual.toFile());

        configurarEntrada(constructor, nodo, esPrimero, segundoPlano, directorioActual);
        configurarSalida(constructor, nodo, directorioActual);

        return constructor;
    }

    private List<String> construirListaComando(NodoComando nodo) {
        String comando = nodo.obtenerComando();
        List<String> argumentos = nodo.obtenerArgumentos();
        List<String> resultado = new ArrayList<>();

        if (COMANDOS_INTRINSECOS_WINDOWS.contains(comando.toLowerCase(Locale.ROOT))) {
            validarSinEncadenamientoCmd(comando);
            for (String argumento : argumentos) {
                validarSinEncadenamientoCmd(argumento);
            }
            resultado.add("cmd.exe");
            resultado.add("/c");
        }

        resultado.add(comando);
        resultado.addAll(argumentos);
        return resultado;
    }

    private void validarSinEncadenamientoCmd(String texto) {
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c == '&' || c == '|' || c == ';' || c == '<' || c == '>' || c == '\n' || c == '\r') {
                throw new IllegalArgumentException(
                        "Secuencia no permitida en comando de consola: '" + c + "'."
                );
            }
        }
    }

    private void configurarEntrada(
            ProcessBuilder constructor,
            NodoComando nodo,
            boolean esPrimero,
            boolean segundoPlano,
            Path directorioActual) {
        if (nodo.obtenerArchivoEntrada() != null) {
            Path rutaEntrada = resolverRutaSegura(directorioActual, nodo.obtenerArchivoEntrada());
            if (!Files.exists(rutaEntrada) || Files.isDirectory(rutaEntrada) || !Files.isReadable(rutaEntrada)) {
                throw new IllegalArgumentException("No se puede leer el archivo de entrada: " + rutaEntrada);
            }
            constructor.redirectInput(ProcessBuilder.Redirect.from(rutaEntrada.toFile()));
        } else if (esPrimero && !segundoPlano) {
            constructor.redirectInput(ProcessBuilder.Redirect.INHERIT);
        }
    }

    private void configurarSalida(
            ProcessBuilder constructor,
            NodoComando nodo,
            Path directorioActual) {
        if (nodo.obtenerArchivoSalida() == null) {
            return;
        }
        Path rutaSalida = resolverRutaSegura(directorioActual, nodo.obtenerArchivoSalida());
        if (Files.exists(rutaSalida) && Files.isDirectory(rutaSalida)) {
            throw new IllegalArgumentException("La ruta de salida corresponde a un directorio: " + rutaSalida);
        }
        Path carpetaPadre = rutaSalida.getParent();
        if (carpetaPadre != null && (!Files.exists(carpetaPadre) || !Files.isDirectory(carpetaPadre))) {
            throw new IllegalArgumentException("El directorio destino no existe: " + carpetaPadre);
        }
        if (nodo.esAnexarSalida()) {
            constructor.redirectOutput(ProcessBuilder.Redirect.appendTo(rutaSalida.toFile()));
        } else {
            constructor.redirectOutput(ProcessBuilder.Redirect.to(rutaSalida.toFile()));
        }
    }

    private Path resolverRutaSegura(Path directorioActual, String ruta) {
        try {
            return directorioActual.resolve(ruta).normalize();
        } catch (InvalidPathException e) {
            throw new IllegalArgumentException("Ruta invalida: " + ruta);
        }
    }

    private List<Process> iniciarProcesos(List<ProcessBuilder> constructores) {
        List<Process> procesos = new ArrayList<>(constructores.size());
        for (ProcessBuilder constructor : constructores) {
            try {
                procesos.add(constructor.start());
            } catch (IOException | SecurityException e) {
                String nombre = constructor.command().isEmpty() ? "" : constructor.command().get(0);
                System.out.println("Error al iniciar el proceso '" + nombre + "': " + e.getMessage());
                destruirProcesos(procesos);
                return List.of();
            }
        }
        return procesos;
    }

    private List<Thread> conectarFlujos(List<NodoComando> nodos, List<Process> procesos) {
        List<Thread> hilos = new ArrayList<>();
        int total = procesos.size();
        Charset charsetConsola = resolverCharsetConsola();

        for (int i = 0; i < total; i++) {
            Process actual = procesos.get(i);
            NodoComando nodoActual = nodos.get(i);

            hilos.add(lanzarConsumidor(
                    new ConsumidorFlujo(actual.getErrorStream(), System.err, charsetConsola),
                    "err-" + actual.pid()
            ));

            boolean tieneSiguiente = i + 1 < total;
            boolean actualRedirigeSalida = nodoActual.obtenerArchivoSalida() != null;

            if (tieneSiguiente) {
                Process siguiente = procesos.get(i + 1);
                boolean siguienteRedirigeEntrada = nodos.get(i + 1).obtenerArchivoEntrada() != null;

                if (!actualRedirigeSalida && !siguienteRedirigeEntrada) {
                    hilos.add(lanzarConsumidor(
                            new ConsumidorFlujo(actual.getInputStream(), siguiente.getOutputStream()),
                            "pipe-" + actual.pid() + "-" + siguiente.pid()
                    ));
                } else {
                    if (!actualRedirigeSalida) {
                        hilos.add(lanzarConsumidor(
                                new ConsumidorFlujo(actual.getInputStream(), System.out, charsetConsola),
                                "out-" + actual.pid()
                        ));
                    }
                    if (!siguienteRedirigeEntrada) {
                        cerrarFlujoSilenciosamente(siguiente.getOutputStream());
                    }
                }
            } else if (!actualRedirigeSalida) {
                hilos.add(lanzarConsumidor(
                        new ConsumidorFlujo(actual.getInputStream(), System.out, charsetConsola),
                        "out-" + actual.pid()
                ));
            }
        }

        return hilos;
    }

    private Charset resolverCharsetConsola() {
        try {
            return Charset.forName("CP850");
        } catch (IllegalCharsetNameException | UnsupportedCharsetException e) {
            return StandardCharsets.UTF_8;
        }
    }

    private Thread lanzarConsumidor(ConsumidorFlujo consumidor, String nombre) {
        Thread hilo = new Thread(consumidor, "consumidor-" + nombre);
        hilo.setDaemon(true);
        hilo.start();
        return hilo;
    }

    private void esperarFinalizacion(List<Process> procesos, List<Thread> hilosConsumidores) {
        try {
            for (Process proceso : procesos) {
                proceso.waitFor();
            }
            for (Thread hilo : hilosConsumidores) {
                hilo.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            destruirProcesos(procesos);
            System.out.println("Ejecucion interrumpida de forma controlada.");
        }
    }

    private void destruirProcesos(List<Process> procesos) {
        for (Process proceso : procesos) {
            if (proceso != null && proceso.isAlive()) {
                try {
                    proceso.descendants().forEach(ProcessHandle::destroyForcibly);
                    proceso.destroyForcibly();
                } catch (SecurityException | UnsupportedOperationException ignored) {
                }
            }
        }
    }

    private void cerrarFlujoSilenciosamente(OutputStream flujo) {
        if (flujo != null) {
            try {
                flujo.close();
            } catch (IOException ignored) {
            }
        }
    }
}
