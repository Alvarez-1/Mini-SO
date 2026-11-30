package com.uniamazonia.miniso.procesos;

import java.time.Instant;

public class BloqueControlProceso {

    private final long pid;
    private final String lineaComando;
    private final Process proceso;
    private final Instant tiempoInicio;
    private final boolean segundoPlano;

    public BloqueControlProceso(Process proceso, String lineaComando, boolean segundoPlano) {
        this.proceso = proceso;
        this.pid = proceso.pid();
        this.lineaComando = lineaComando;
        this.tiempoInicio = Instant.now();
        this.segundoPlano = segundoPlano;
    }

    public long obtenerPid() {
        return pid;
    }

    public String obtenerLineaComando() {
        return lineaComando;
    }

    public Process obtenerProceso() {
        return proceso;
    }

    public Instant obtenerTiempoInicio() {
        return tiempoInicio;
    }

    public boolean esSegundoPlano() {
        return segundoPlano;
    }

    public String obtenerEstado() {
        if (proceso.isAlive()) {
            return "EJECUTANDO";
        }
        try {
            return "TERMINADO (" + proceso.exitValue() + ")";
        } catch (IllegalThreadStateException e) {
            return "EJECUTANDO";
        }
    }
}
