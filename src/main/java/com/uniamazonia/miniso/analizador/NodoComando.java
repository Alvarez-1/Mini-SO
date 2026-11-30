package com.uniamazonia.miniso.analizador;

import java.util.List;

public class NodoComando {

    private final String comando;
    private final List<String> argumentos;
    private final String archivoEntrada;
    private final String archivoSalida;
    private final boolean anexarSalida;

    public NodoComando(
            String comando,
            List<String> argumentos,
            String archivoEntrada,
            String archivoSalida,
            boolean anexarSalida) {
        this.comando = comando;
        this.argumentos = argumentos == null ? List.of() : List.copyOf(argumentos);
        this.archivoEntrada = archivoEntrada;
        this.archivoSalida = archivoSalida;
        this.anexarSalida = anexarSalida;
    }

    public String obtenerComando() {
        return comando;
    }

    public List<String> obtenerArgumentos() {
        return argumentos;
    }

    public String obtenerArchivoEntrada() {
        return archivoEntrada;
    }

    public String obtenerArchivoSalida() {
        return archivoSalida;
    }

    public boolean esAnexarSalida() {
        return anexarSalida;
    }

    public boolean tieneRedirecciones() {
        return archivoEntrada != null || archivoSalida != null;
    }
}
