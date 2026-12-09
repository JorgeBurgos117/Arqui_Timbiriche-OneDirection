package juego.conblackboard;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import juego.contenido.EstadoJuego;
import juego.modelo.EventoModelo;
import juego.modelo.SujetoObservado;
import juego.objetosNegocio.Cuadro;
import juego.objetosNegocio.Linea;

/**
 * "Sink" común del modelo de juego del cliente: le meten eventos la FuenteJugador (lo que
 * contestó el anfitrión) o el ControlModeloJuego (errores locales). Es el sujeto observado y
 * guarda el último estado, de donde salen las consultas de la fachada.
 */
public class ColaEventos extends SujetoObservado {

    private final Queue<EventoModelo> eventos = new LinkedList<>();
    private EstadoJuego ultimoEstado;
    private final List<Linea> lineas = new ArrayList<>();
    private final List<Cuadro> cuadros = new ArrayList<>();

    public void agregar(EventoModelo evento, EstadoJuego estado) {
        synchronized (this) {
            eventos.add(evento);
            if (estado != null) {
                ultimoEstado = estado;
            }
            if (evento == EventoModelo.PARTIDA_INICIADA) {
                lineas.clear();
                cuadros.clear();
            } else if (evento == EventoModelo.JUGADA_REALIZADA && estado != null && estado.getUltimaJugada() != null) {
                lineas.add(estado.getUltimaJugada().getLinea());
                cuadros.addAll(estado.getUltimaJugada().getCuadrosCompletados());
            }
        }
        // Se avisa fuera del candado: los observadores vuelven a consultar a la cola
        EventoModelo siguiente = recuperar();
        if (siguiente != null) {
            notificarObservadores(siguiente);
        }
    }

    public synchronized EventoModelo recuperar() {
        return eventos.poll();
    }

    public synchronized EstadoJuego getUltimoEstado() {
        return ultimoEstado;
    }

    public synchronized List<Linea> getLineas() {
        return List.copyOf(lineas);
    }

    public synchronized List<Cuadro> getCuadros() {
        return List.copyOf(cuadros);
    }
}
