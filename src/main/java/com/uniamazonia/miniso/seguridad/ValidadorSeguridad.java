package com.uniamazonia.miniso.seguridad;

import com.uniamazonia.miniso.analizador.ExcepcionSintaxis;
import java.nio.file.InvalidPathException;
import java.nio.file.Paths;

public final class ValidadorSeguridad {

    private static final String CARACTERES_PROHIBIDOS_WINDOWS = "<>\"|?*";

    private ValidadorSeguridad() {
    }

    public static void validarLinea(String linea) throws ExcepcionSintaxis {
        if (linea == null) {
            throw new ExcepcionSintaxis("La instruccion no puede ser nula.");
        }

        boolean enComillasDobles = false;
        boolean enComillasSimples = false;
        int longitud = linea.length();

        for (int i = 0; i < longitud; i++) {
            char actual = linea.charAt(i);

            if (actual == '"' && !enComillasSimples) {
                enComillasDobles = !enComillasDobles;
                continue;
            }
            if (actual == '\'' && !enComillasDobles) {
                enComillasSimples = !enComillasSimples;
                continue;
            }
            if (enComillasDobles || enComillasSimples) {
                continue;
            }

            validarCaracterFueraDeComillas(linea, i, actual);
        }

        if (enComillasDobles || enComillasSimples) {
            throw new ExcepcionSintaxis("Error de sintaxis: comillas sin cerrar.");
        }
    }

    private static void validarCaracterFueraDeComillas(String linea, int indice, char actual)
            throws ExcepcionSintaxis {
        char siguiente = indice + 1 < linea.length() ? linea.charAt(indice + 1) : '\0';

        if (actual == ';') {
            throw new ExcepcionSintaxis("Operador de encadenamiento no autorizado: ';'.");
        }
        if (actual == '`') {
            throw new ExcepcionSintaxis("Sustitucion de comandos no autorizada: '`'.");
        }
        if (actual == '$' && siguiente == '(') {
            throw new ExcepcionSintaxis("Sustitucion de comandos no autorizada: '$()'.");
        }
        if (actual == '|' && siguiente == '|') {
            throw new ExcepcionSintaxis("Operador de encadenamiento no autorizado: '||'.");
        }
        if (actual == '&') {
            if (siguiente == '&') {
                throw new ExcepcionSintaxis("Operador de encadenamiento no autorizado: '&&'.");
            }
            if (!soloEspaciosDespues(linea, indice + 1)) {
                throw new ExcepcionSintaxis("El operador '&' solo puede aparecer al final de la instruccion.");
            }
        }
    }

    private static boolean soloEspaciosDespues(String linea, int indiceInicio) {
        for (int i = indiceInicio; i < linea.length(); i++) {
            if (!Character.isWhitespace(linea.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    public static void validarNombreArchivo(String nombreArchivo) throws ExcepcionSintaxis {
        if (nombreArchivo == null || nombreArchivo.isBlank()) {
            throw new ExcepcionSintaxis("El nombre del archivo de redireccion no puede estar vacio.");
        }

        for (int i = 0; i < nombreArchivo.length(); i++) {
            char c = nombreArchivo.charAt(i);
            if (c < 32 || CARACTERES_PROHIBIDOS_WINDOWS.indexOf(c) >= 0) {
                throw new ExcepcionSintaxis("Caracter invalido en nombre de archivo: '" + c + "'.");
            }
            if (c == ':' && !esSeparadorUnidadValido(nombreArchivo, i)) {
                throw new ExcepcionSintaxis("Caracter ':' invalido en nombre de archivo.");
            }
        }

        try {
            Paths.get(nombreArchivo);
        } catch (InvalidPathException e) {
            throw new ExcepcionSintaxis("Ruta de archivo invalida para Windows: " + nombreArchivo);
        }
    }

    private static boolean esSeparadorUnidadValido(String ruta, int indiceDosPuntos) {
        return indiceDosPuntos == 1 && Character.isLetter(ruta.charAt(0));
    }
}
