package com.uniamazonia.miniso.procesos;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class ConsumidorFlujo implements Runnable {

    private static final int TAMANO_BUFFER = 8192;

    private final InputStream entrada;
    private final OutputStream salida;
    private final Charset charsetOrigen;
    private final boolean cerrarSalidaAlFinalizar;

    public ConsumidorFlujo(InputStream entrada, OutputStream salida) {
        this(entrada, salida, null);
    }

    public ConsumidorFlujo(InputStream entrada, OutputStream salida, Charset charsetOrigen) {
        this.entrada = entrada;
        this.salida = salida;
        this.charsetOrigen = charsetOrigen;
        this.cerrarSalidaAlFinalizar = salida != null && salida != System.out && salida != System.err;
    }

    @Override
    public void run() {
        if (entrada == null) {
            cerrarFlujoSalidaSiCorresponde();
            return;
        }

        try {
            if (charsetOrigen != null) {
                transferirComoTexto();
            } else {
                transferirComoBytes();
            }
        } catch (IOException ignored) {
        } finally {
            cerrarFlujoEntrada();
            cerrarFlujoSalidaSiCorresponde();
        }
    }

    private void transferirComoBytes() throws IOException {
        byte[] buffer = new byte[TAMANO_BUFFER];
        int bytesLeidos;
        while ((bytesLeidos = entrada.read(buffer)) != -1) {
            if (salida != null) {
                salida.write(buffer, 0, bytesLeidos);
                salida.flush();
            }
        }
    }

    private void transferirComoTexto() throws IOException {
        InputStreamReader lector = new InputStreamReader(entrada, charsetOrigen);
        char[] buffer = new char[TAMANO_BUFFER];
        int caracteresLeidos;
        while ((caracteresLeidos = lector.read(buffer)) != -1) {
            if (salida == null) {
                continue;
            }
            String fragmento = new String(buffer, 0, caracteresLeidos);
            if (salida instanceof PrintStream flujoImpresion) {
                flujoImpresion.print(fragmento);
                flujoImpresion.flush();
            } else {
                salida.write(fragmento.getBytes(StandardCharsets.UTF_8));
                salida.flush();
            }
        }
    }

    private void cerrarFlujoEntrada() {
        try {
            entrada.close();
        } catch (IOException ignored) {
        }
    }

    private void cerrarFlujoSalidaSiCorresponde() {
        if (cerrarSalidaAlFinalizar) {
            try {
                salida.flush();
                salida.close();
            } catch (IOException ignored) {
            }
        }
    }
}
