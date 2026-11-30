package com.uniamazonia.miniso.procesos;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class ConsumidorFlujo implements Runnable {

    private static final int TAMANO_BUFFER = 8192;

    private final InputStream entrada;
    private final OutputStream salida;
    private final boolean cerrarSalidaAlFinalizar;

    public ConsumidorFlujo(InputStream entrada, OutputStream salida) {
        this.entrada = entrada;
        this.salida = salida;
        this.cerrarSalidaAlFinalizar = salida != null && salida != System.out && salida != System.err;
    }

    @Override
    public void run() {
        if (entrada == null) {
            cerrarFlujoSalidaSiCorresponde();
            return;
        }

        byte[] buffer = new byte[TAMANO_BUFFER];
        try {
            int bytesLeidos;
            while ((bytesLeidos = entrada.read(buffer)) != -1) {
                if (salida != null) {
                    salida.write(buffer, 0, bytesLeidos);
                    salida.flush();
                }
            }
        } catch (IOException ignored) {
        } finally {
            cerrarFlujoEntrada();
            cerrarFlujoSalidaSiCorresponde();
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
