package com.uniamazonia.miniso.nucleo;

import com.uniamazonia.miniso.internos.ComandoInterno;
import com.uniamazonia.miniso.internos.RegistroComandos;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MotorShell {

    private static final Pattern PATRON_TOKENS = Pattern.compile("\"([^\"]*)\"|'([^']*)'|(\\S+)");

    private final ContextoShell contexto;
    private final RegistroComandos registro;

    public MotorShell(ContextoShell contexto, RegistroComandos registro) {
        this.contexto = contexto;
        this.registro = registro;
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

        List<String> tokens = dividirTokens(linea);
        if (tokens.isEmpty()) {
            return;
        }

        String nombreComando = tokens.get(0);
        String[] argumentos = tokens.subList(1, tokens.size()).toArray(new String[0]);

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

    private List<String> dividirTokens(String linea) {
        List<String> tokens = new ArrayList<>();
        Matcher buscador = PATRON_TOKENS.matcher(linea.trim());
        while (buscador.find()) {
            if (buscador.group(1) != null) {
                tokens.add(buscador.group(1));
            } else if (buscador.group(2) != null) {
                tokens.add(buscador.group(2));
            } else {
                tokens.add(buscador.group(3));
            }
        }
        return tokens;
    }
}
