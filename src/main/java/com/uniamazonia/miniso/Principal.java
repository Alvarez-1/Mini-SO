package com.uniamazonia.miniso;

import com.uniamazonia.miniso.internos.RegistroComandos;
import com.uniamazonia.miniso.nucleo.ContextoShell;
import com.uniamazonia.miniso.nucleo.MotorShell;
import com.uniamazonia.miniso.procesos.GestorProcesos;

public class Principal {

    public static void main(String[] args) {
        ContextoShell contexto = new ContextoShell();
        Runtime.getRuntime().addShutdownHook(
                new Thread(contexto::detenerTodosLosProcesos, "cierre-miniso")
        );

        RegistroComandos registro = new RegistroComandos();
        registro.registrarComandosPorDefecto();

        GestorProcesos gestorProcesos = new GestorProcesos();
        MotorShell motor = new MotorShell(contexto, registro, gestorProcesos);
        motor.iniciar();
    }
}
