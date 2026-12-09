package juego.conblackboard;

import java.util.List;
import juego.contenido.EstadoJuego;
import juego.modelo.IConsultaModeloJuego;
import juego.modelo.IObservadorModeloJuego;
import juego.modelo.IOperacionesModeloJuego;
import juego.objetosNegocio.Cuadro;
import juego.objetosNegocio.EstadoPartida;
import juego.objetosNegocio.Jugada;
import juego.objetosNegocio.Jugador;
import juego.objetosNegocio.Linea;
import juego.objetosNegocio.PuntoSeleccionado;

/**
 * Lo público no cambia: misma fachada e interfaces que usa el MVC. Por dentro, las operaciones
 * van al ControlModeloJuego (Blackboard) y las consultas salen del último estado de la ColaEventos.
 */
public class FachadaModeloJuego implements IOperacionesModeloJuego, IConsultaModeloJuego {

    private final ControlModeloJuego control;
    private final ColaEventos cola;

    public FachadaModeloJuego(ControlModeloJuego control, ColaEventos cola) {
        this.control = control;
        this.cola = cola;
    }

    @Override
    public void seleccionarPunto(int fila, int columna, String nombreJugador) {
        control.seleccionarPunto(fila, columna, nombreJugador);
    }

    @Override
    public void jugarLinea(int fila, int columna, String nombreJugador) {
        control.jugarLinea(fila, columna, nombreJugador);
    }

    @Override
    public void solicitarInicio(String nombreJugador) {
        control.solicitarInicio(nombreJugador);
    }

    @Override
    public void solicitarTerminar(String nombreJugador) {
        control.solicitarTerminar(nombreJugador);
    }

    @Override
    public void abandonarPartida(String nombreJugador) {
        control.abandonarPartida(nombreJugador);
    }

    @Override
    public int getFilas() {
        EstadoJuego e = cola.getUltimoEstado();
        return e == null ? 0 : e.getFilas();
    }

    @Override
    public int getColumnas() {
        EstadoJuego e = cola.getUltimoEstado();
        return e == null ? 0 : e.getColumnas();
    }

    @Override
    public List<Linea> getLineasMarcadas() {
        return cola.getLineas();
    }

    @Override
    public List<Cuadro> getCuadros() {
        return cola.getCuadros();
    }

    @Override
    public PuntoSeleccionado getPuntoSeleccionado() {
        EstadoJuego e = cola.getUltimoEstado();
        return e == null ? null : e.getPuntoSeleccionado();
    }

    @Override
    public Jugada getUltimaJugada() {
        EstadoJuego e = cola.getUltimoEstado();
        return e == null ? null : e.getUltimaJugada();
    }

    @Override
    public List<Jugador> getJugadores() {
        EstadoJuego e = cola.getUltimoEstado();
        return e == null ? List.of() : e.getJugadores();
    }

    @Override
    public Jugador getJugadorActual() {
        EstadoJuego e = cola.getUltimoEstado();
        return e == null ? null : e.getJugadorActual();
    }

    @Override
    public EstadoPartida getEstadoPartida() {
        EstadoJuego e = cola.getUltimoEstado();
        return e == null ? EstadoPartida.EN_ESPERA : e.getEstado();
    }

    @Override
    public String getMotivoRechazo() {
        EstadoJuego e = cola.getUltimoEstado();
        return e == null ? null : e.getMotivoRechazo();
    }

    @Override
    public String getJugadorRechazado() {
        EstadoJuego e = cola.getUltimoEstado();
        return e == null ? null : e.getJugadorRechazado();
    }

    @Override
    public String getMotivoFin() {
        EstadoJuego e = cola.getUltimoEstado();
        return e == null ? null : e.getMotivoFin();
    }

    public void agregarObservador(IObservadorModeloJuego observador) {
        cola.agregarObservador(observador);
    }

    public void eliminarObservador(IObservadorModeloJuego observador) {
        cola.eliminarObservador(observador);
    }
}
