package juego.fuentejugador;

import blackboard.Entrada;
import fuenteconocimiento.FuenteConocimiento;
import java.util.Set;
import juego.conblackboard.ColaEventos;
import juego.contenido.EstadoJuego;
import juego.contenido.Publicacion;
import juego.contenido.TipoPublicacion;
import juego.modelo.EventoModelo;
import juego.objetosNegocio.EstadoPartida;
import mensajeria.IMensajeria;

/**
 * Fuente de cada jugador: publica sus movimientos como *_PENDIENTE y, cuando el anfitrión
 * contesta, mete el EstadoJuego en la ColaEventos para que lo vea el MVC.
 */
public class FuenteJugador extends FuenteConocimiento {

    private static final Set<TipoPublicacion> INTERESES = Set.of(
            TipoPublicacion.SALA_ACTUALIZADA, TipoPublicacion.UNION_RECHAZADA,
            TipoPublicacion.PARTIDA_INICIADA, TipoPublicacion.SELECCION_VALIDADA,
            TipoPublicacion.JUGADA_VALIDADA, TipoPublicacion.JUGADA_RECHAZADA,
            TipoPublicacion.PARTIDA_TERMINADA);

    private final String jugador;
    private final ColaEventos cola;

    public FuenteJugador(String nombre, IMensajeria mensajeria, String jugador, ColaEventos cola) {
        super(nombre, mensajeria);
        this.jugador = jugador;
        this.cola = cola;
    }

    /** Ya registrada con el Blackboard: pide unirse a la partida. */
    @Override
    protected void alRegistrarse() {
        enviarMovimiento(TipoPublicacion.UNION_PENDIENTE, new Publicacion(jugador));
    }

    /** Solo publica la petición; la respuesta llega después por procesar(). */
    public boolean enviarMovimiento(TipoPublicacion tipo, Publicacion movimiento) {
        try {
            publicar(tipo.name(), movimiento.aJSON());
            return true;
        } catch (RuntimeException e) {
            System.err.println("[" + nombre + "] No se pudo publicar " + tipo + ": " + e.getMessage());
            return false;
        }
    }

    @Override
    protected boolean leInteresa(String tipo) {
        TipoPublicacion t = TipoPublicacion.de(tipo);
        return t != null && INTERESES.contains(t);
    }

    @Override
    public void procesar(Entrada entrada) {
        TipoPublicacion tipo = TipoPublicacion.de(entrada.getTipo());
        if (tipo == null) {
            return;
        }
        EstadoJuego estado = EstadoJuego.deJSON(entrada.getContenido());
        switch (tipo) {
            case SALA_ACTUALIZADA -> cola.agregar(EventoModelo.SALA_ACTUALIZADA, estado);
            case UNION_RECHAZADA -> {
                if (nombre.equals(estado.getJugadorRechazado())) {
                    estado.setJugadorRechazado(jugador);
                    cola.agregar(EventoModelo.UNION_RECHAZADA, estado);
                }
            }
            case PARTIDA_INICIADA -> cola.agregar(EventoModelo.PARTIDA_INICIADA, estado);
            case SELECCION_VALIDADA -> cola.agregar(EventoModelo.SELECCION_CAMBIADA, estado);
            case JUGADA_VALIDADA -> {
                cola.agregar(EventoModelo.JUGADA_REALIZADA, estado);
                if (estado.getEstado() == EstadoPartida.TERMINADA) {
                    cola.agregar(EventoModelo.PARTIDA_TERMINADA, estado);
                }
            }
            case JUGADA_RECHAZADA -> cola.agregar(EventoModelo.JUGADA_INVALIDA, estado);
            case PARTIDA_TERMINADA -> cola.agregar(EventoModelo.PARTIDA_TERMINADA, estado);
            default -> { }
        }
    }

    public String getJugador() {
        return jugador;
    }
}
