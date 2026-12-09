package controlador;

import presentacion.modelo.IOperacionesModeloPresentacion;

/** Acciones de la partida fuera del turno: iniciar, terminar y abandonar. */
public class ControlPartida {

    private final IOperacionesModeloPresentacion modelo;
    private final Runnable alSalir;

    public ControlPartida(IOperacionesModeloPresentacion modelo, Runnable alSalir) {
        this.modelo = modelo;
        this.alSalir = alSalir;
    }

    public void solicitarInicio() {
        modelo.solicitarInicio();
    }

    public void solicitarTerminar() {
        modelo.solicitarTerminar();
    }

    public void abandonarPartida() {
        modelo.abandonarPartida();
        alSalir.run();
    }

    /** Cierra sin avisar a la partida (por ejemplo cuando el anfitrión rechazó la unión). */
    public void salir() {
        alSalir.run();
    }
}
