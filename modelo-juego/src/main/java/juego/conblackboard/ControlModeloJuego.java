package juego.conblackboard;

import juego.contenido.EstadoJuego;
import juego.contenido.Publicacion;
import juego.contenido.TipoPublicacion;
import juego.fuentejugador.FuenteJugador;
import juego.modelo.EventoModelo;

/**
 * Antes llamaba a la Partida y regresaba el resultado. Ahora solo manda la petición por la
 * FuenteJugador (asíncrono). Si ni siquiera se pudo enviar, deja el error en la ColaEventos.
 */
public class ControlModeloJuego {

    private final FuenteJugador fuente;
    private final ColaEventos cola;

    public ControlModeloJuego(FuenteJugador fuente, ColaEventos cola) {
        this.fuente = fuente;
        this.cola = cola;
    }

    public void seleccionarPunto(int fila, int columna, String nombreJugador) {
        enviar(TipoPublicacion.SELECCION_PENDIENTE, new Publicacion(nombreJugador, fila, columna));
    }

    public void jugarLinea(int fila, int columna, String nombreJugador) {
        enviar(TipoPublicacion.JUGADA_PENDIENTE, new Publicacion(nombreJugador, fila, columna));
    }

    public void solicitarInicio(String nombreJugador) {
        enviar(TipoPublicacion.INICIO_PENDIENTE, new Publicacion(nombreJugador));
    }

    public void solicitarTerminar(String nombreJugador) {
        enviar(TipoPublicacion.TERMINO_PENDIENTE, new Publicacion(nombreJugador));
    }

    public void abandonarPartida(String nombreJugador) {
        fuente.enviarMovimiento(TipoPublicacion.ABANDONO_PENDIENTE, new Publicacion(nombreJugador));
        fuente.abandonar();
    }

    private void enviar(TipoPublicacion tipo, Publicacion movimiento) {
        if (!fuente.enviarMovimiento(tipo, movimiento)) {
            cola.agregar(EventoModelo.JUGADA_INVALIDA, EstadoJuego.conRechazo(cola.getUltimoEstado(),
                    movimiento.getJugador(), "No hay conexión con la partida"));
        }
    }
}
