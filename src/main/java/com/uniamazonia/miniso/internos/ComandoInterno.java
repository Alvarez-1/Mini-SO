package com.uniamazonia.miniso.internos;

import com.uniamazonia.miniso.nucleo.ContextoShell;

public interface ComandoInterno {

    String obtenerNombre();

    String obtenerDescripcion();

    void ejecutar(String[] argumentos, ContextoShell contexto);
}
