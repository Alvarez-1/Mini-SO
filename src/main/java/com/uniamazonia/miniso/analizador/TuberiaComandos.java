package com.uniamazonia.miniso.analizador;

import java.util.List;

public class TuberiaComandos {

    private final List<NodoComando> nodos;
    private final boolean segundoPlano;

    public TuberiaComandos(List<NodoComando> nodos, boolean segundoPlano) {
        this.nodos = nodos == null ? List.of() : List.copyOf(nodos);
        this.segundoPlano = segundoPlano;
    }

    public List<NodoComando> obtenerNodos() {
        return nodos;
    }

    public boolean esSegundoPlano() {
        return segundoPlano;
    }

    public boolean esComandoSimple() {
        return nodos.size() == 1 && !segundoPlano && !nodos.get(0).tieneRedirecciones();
    }
}
