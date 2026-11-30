package com.uniamazonia.miniso.analizador;

import com.uniamazonia.miniso.seguridad.ValidadorSeguridad;
import java.util.ArrayList;
import java.util.List;

public class AnalizadorComandos {

    private enum TipoToken {
        PALABRA,
        TUBERIA,
        REDIR_ENTRADA,
        REDIR_SALIDA,
        REDIR_ANEXAR,
        SEGUNDO_PLANO
    }

    private enum EstadoTokenizador {
        NORMAL,
        COMILLA_DOBLE,
        COMILLA_SIMPLE
    }

    private record Token(TipoToken tipo, String valor) {
    }

    public TuberiaComandos analizar(String linea) throws ExcepcionSintaxis {
        ValidadorSeguridad.validarLinea(linea);

        List<Token> tokens = tokenizar(linea);
        if (tokens.isEmpty()) {
            return new TuberiaComandos(List.of(), false);
        }

        boolean segundoPlano = false;
        if (tokens.get(tokens.size() - 1).tipo() == TipoToken.SEGUNDO_PLANO) {
            segundoPlano = true;
            tokens.remove(tokens.size() - 1);
            if (tokens.isEmpty()) {
                throw new ExcepcionSintaxis("Falta el comando antes del operador '&'.");
            }
        }

        List<NodoComando> nodos = construirNodos(tokens);
        return new TuberiaComandos(nodos, segundoPlano);
    }

    private List<Token> tokenizar(String linea) throws ExcepcionSintaxis {
        List<Token> tokens = new ArrayList<>();
        StringBuilder buffer = new StringBuilder();
        EstadoTokenizador estado = EstadoTokenizador.NORMAL;
        boolean enPalabra = false;

        int i = 0;
        while (i < linea.length()) {
            char c = linea.charAt(i);

            if (estado == EstadoTokenizador.COMILLA_DOBLE) {
                if (c == '"') {
                    estado = EstadoTokenizador.NORMAL;
                } else {
                    buffer.append(c);
                }
                i++;
                continue;
            }

            if (estado == EstadoTokenizador.COMILLA_SIMPLE) {
                if (c == '\'') {
                    estado = EstadoTokenizador.NORMAL;
                } else {
                    buffer.append(c);
                }
                i++;
                continue;
            }

            if (Character.isWhitespace(c)) {
                if (enPalabra) {
                    tokens.add(new Token(TipoToken.PALABRA, buffer.toString()));
                    buffer.setLength(0);
                    enPalabra = false;
                }
                i++;
                continue;
            }

            if (c == '"') {
                estado = EstadoTokenizador.COMILLA_DOBLE;
                enPalabra = true;
                i++;
                continue;
            }

            if (c == '\'') {
                estado = EstadoTokenizador.COMILLA_SIMPLE;
                enPalabra = true;
                i++;
                continue;
            }

            if (esOperador(c)) {
                if (enPalabra) {
                    tokens.add(new Token(TipoToken.PALABRA, buffer.toString()));
                    buffer.setLength(0);
                    enPalabra = false;
                }
                i += agregarTokenOperador(tokens, linea, i, c);
                continue;
            }

            buffer.append(c);
            enPalabra = true;
            i++;
        }

        if (estado != EstadoTokenizador.NORMAL) {
            throw new ExcepcionSintaxis("Error de sintaxis: comillas sin cerrar.");
        }

        if (enPalabra) {
            tokens.add(new Token(TipoToken.PALABRA, buffer.toString()));
        }

        return tokens;
    }

    private boolean esOperador(char c) {
        return c == '|' || c == '<' || c == '>' || c == '&';
    }

    private int agregarTokenOperador(List<Token> tokens, String linea, int indice, char c) {
        if (c == '|') {
            tokens.add(new Token(TipoToken.TUBERIA, "|"));
            return 1;
        }
        if (c == '<') {
            tokens.add(new Token(TipoToken.REDIR_ENTRADA, "<"));
            return 1;
        }
        if (c == '&') {
            tokens.add(new Token(TipoToken.SEGUNDO_PLANO, "&"));
            return 1;
        }
        if (indice + 1 < linea.length() && linea.charAt(indice + 1) == '>') {
            tokens.add(new Token(TipoToken.REDIR_ANEXAR, ">>"));
            return 2;
        }
        tokens.add(new Token(TipoToken.REDIR_SALIDA, ">"));
        return 1;
    }

    private List<NodoComando> construirNodos(List<Token> tokens) throws ExcepcionSintaxis {
        List<NodoComando> nodos = new ArrayList<>();
        int inicioSegmento = 0;

        for (int i = 0; i <= tokens.size(); i++) {
            boolean esFin = (i == tokens.size());
            boolean esTuberia = !esFin && tokens.get(i).tipo() == TipoToken.TUBERIA;

            if (esFin || esTuberia) {
                if (i == inicioSegmento) {
                    throw new ExcepcionSintaxis("Error de sintaxis: tuberia vacia o operador '|' mal ubicado.");
                }
                List<Token> segmento = tokens.subList(inicioSegmento, i);
                nodos.add(construirNodo(segmento));
                inicioSegmento = i + 1;
            }
        }

        return nodos;
    }

    private NodoComando construirNodo(List<Token> segmento) throws ExcepcionSintaxis {
        String comando = null;
        List<String> argumentos = new ArrayList<>();
        String archivoEntrada = null;
        String archivoSalida = null;
        boolean anexarSalida = false;

        int i = 0;
        while (i < segmento.size()) {
            Token actual = segmento.get(i);

            switch (actual.tipo()) {
                case PALABRA -> {
                    if (comando == null) {
                        comando = actual.valor();
                    } else {
                        argumentos.add(actual.valor());
                    }
                    i++;
                }
                case REDIR_ENTRADA -> {
                    if (archivoEntrada != null) {
                        throw new ExcepcionSintaxis("Redireccion de entrada duplicada en el mismo comando.");
                    }
                    archivoEntrada = obtenerArchivoRedireccion(segmento, i, "<");
                    i += 2;
                }
                case REDIR_SALIDA, REDIR_ANEXAR -> {
                    if (archivoSalida != null) {
                        throw new ExcepcionSintaxis("Redireccion de salida duplicada en el mismo comando.");
                    }
                    archivoSalida = obtenerArchivoRedireccion(segmento, i, actual.valor());
                    anexarSalida = (actual.tipo() == TipoToken.REDIR_ANEXAR);
                    i += 2;
                }
                case SEGUNDO_PLANO ->
                    throw new ExcepcionSintaxis("El operador '&' solo puede aparecer al final de la instruccion.");
                case TUBERIA ->
                    throw new ExcepcionSintaxis("Operador '|' inesperado.");
            }
        }

        if (comando == null || comando.isBlank()) {
            throw new ExcepcionSintaxis("Falta el nombre del comando antes de la redireccion.");
        }

        return new NodoComando(comando, argumentos, archivoEntrada, archivoSalida, anexarSalida);
    }

    private String obtenerArchivoRedireccion(List<Token> segmento, int indiceOperador, String operador)
            throws ExcepcionSintaxis {
        if (indiceOperador + 1 >= segmento.size()) {
            throw new ExcepcionSintaxis("Falta el archivo despues del operador '" + operador + "'.");
        }
        Token siguiente = segmento.get(indiceOperador + 1);
        if (siguiente.tipo() != TipoToken.PALABRA) {
            throw new ExcepcionSintaxis("Se esperaba un nombre de archivo despues de '" + operador + "'.");
        }
        ValidadorSeguridad.validarNombreArchivo(siguiente.valor());
        return siguiente.valor();
    }
}
