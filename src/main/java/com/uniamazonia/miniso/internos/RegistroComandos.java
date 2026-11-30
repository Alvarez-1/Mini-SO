package com.uniamazonia.miniso.internos;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class RegistroComandos {

    private final Map<String, ComandoInterno> comandos;

    public RegistroComandos() {
        this.comandos = new LinkedHashMap<>();
    }

    public void registrar(ComandoInterno comando) {
        if (comando == null || comando.obtenerNombre() == null || comando.obtenerNombre().isBlank()) {
            return;
        }
        String clave = comando.obtenerNombre().trim().toLowerCase(Locale.ROOT);
        comandos.put(clave, comando);
    }

    public ComandoInterno buscar(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return null;
        }
        return comandos.get(nombre.trim().toLowerCase(Locale.ROOT));
    }

    public Collection<ComandoInterno> obtenerTodos() {
        return Collections.unmodifiableCollection(comandos.values());
    }

    public void registrarComandosPorDefecto() {
        ComandoNavegacion.registrarTodos(this);
        registrar(new ComandoTrabajos());
        registrar(new ComandoMatar());
        registrar(new ComandoBuscarTexto());
        registrar(new ComandoEstadoMemoria());
    }
}
