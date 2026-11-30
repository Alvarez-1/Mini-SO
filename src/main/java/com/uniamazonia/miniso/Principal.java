package com.uniamazonia.miniso;

import com.uniamazonia.miniso.internos.ComandoNavegacion;
import com.uniamazonia.miniso.internos.RegistroComandos;
import com.uniamazonia.miniso.nucleo.ContextoShell;
import com.uniamazonia.miniso.nucleo.MotorShell;

public class Principal {

    public static void main(String[] args) {
        ContextoShell contexto = new ContextoShell();
        RegistroComandos registro = new RegistroComandos();
        ComandoNavegacion.registrarTodos(registro);

        MotorShell motor = new MotorShell(contexto, registro);
        motor.iniciar();
    }
}
