package juego.fuentejuego;

import blackboard.Entrada;
import blackboard.Json;
import blackboard.Protocolo;
import fuenteconocimiento.FuenteConocimiento;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import juego.contenido.EstadoJuego;
import juego.contenido.Publicacion;
import juego.contenido.TipoPublicacion;
import juego.modelo.FachadaModeloJuego;
import juego.objetosNegocio.EstadoPartida;
import juego.objetosNegocio.Jugador;
import juego.objetosNegocio.Partida;
import juego.objetosNegocio.Tablero;
import mensajeria.IMensajeria;

/**
 * Fuente del anfitrión con las REGLAS: lee las peticiones pendientes de los jugadores,
 * las valida con la FachadaModeloJuego (Partida) y publica el resultado como EstadoJuego.
 * Antes de iniciar también administra la sala (quién se ha unido).
 */
public class FuenteModeloJuego extends FuenteConocimiento {

    public static final int MINIMO_JUGADORES = 2;

    private static final Set<TipoPublicacion> INTERESES = Set.of(
            TipoPublicacion.UNION_PENDIENTE, TipoPublicacion.INICIO_PENDIENTE,
            TipoPublicacion.SELECCION_PENDIENTE, TipoPublicacion.JUGADA_PENDIENTE,
            TipoPublicacion.TERMINO_PENDIENTE, TipoPublicacion.ABANDONO_PENDIENTE);

    private final int puntosPorLado;
    private final int maximoJugadores;
    private final String anfitrion;

    // jugador -> buzón de su FuenteJugador (para saber quién se desconectó)
    private final Map<String, String> sala = new LinkedHashMap<>();
    private FachadaModeloJuego fachada;

    public FuenteModeloJuego(String nombre, IMensajeria mensajeria, String anfitrion,
                             int puntosPorLado, int maximoJugadores) {
        super(nombre, mensajeria);
        this.anfitrion = anfitrion;
        this.puntosPorLado = puntosPorLado;
        this.maximoJugadores = maximoJugadores;
    }

    @Override
    protected boolean leInteresa(String tipo) {
        TipoPublicacion t = TipoPublicacion.de(tipo);
        return Protocolo.FUENTE_ELIMINADA.equals(tipo) || (t != null && INTERESES.contains(t));
    }

    @Override
    public synchronized void procesar(Entrada entrada) {
        if (Protocolo.FUENTE_ELIMINADA.equals(entrada.getTipo())) {
            atenderDesconexion(Json.texto(Json.leerObjeto(entrada.getContenido()), "fuente"));
            return;
        }
        TipoPublicacion tipo = TipoPublicacion.de(entrada.getTipo());
        if (tipo == null || !INTERESES.contains(tipo)) {
            return;
        }
        Publicacion p = Publicacion.deJSON(entrada.getContenido());
        switch (tipo) {
            case UNION_PENDIENTE -> atenderUnion(p, entrada.getFuente());
            case INICIO_PENDIENTE -> atenderInicio(p);
            case SELECCION_PENDIENTE -> atenderSeleccion(p);
            case JUGADA_PENDIENTE -> atenderJugada(p);
            case TERMINO_PENDIENTE -> atenderFin(p.getJugador(), false);
            case ABANDONO_PENDIENTE -> atenderFin(p.getJugador(), true);
            default -> { }
        }
    }

    // ===================== sala =====================

    private void atenderUnion(Publicacion p, String buzon) {
        String nombre = p.getJugador() == null ? "" : p.getJugador().trim();
        String motivo = null;
        if (fachada != null) {
            motivo = "La partida ya comenzó";
        } else if (nombre.isEmpty()) {
            motivo = "El nombre no puede estar vacío";
        } else if (sala.containsKey(nombre)) {
            motivo = buzon.equals(sala.get(nombre)) ? null : "Ya hay un jugador llamado " + nombre;
        } else if (sala.size() >= maximoJugadores) {
            motivo = "La sala está llena (" + maximoJugadores + " jugadores)";
        }
        if (motivo != null) {
            EstadoJuego rechazo = estadoSala();
            rechazo.setJugadorRechazado(buzon);   // el rechazo va dirigido a ESE buzón
            rechazo.setMotivoRechazo(motivo);
            publicar(TipoPublicacion.UNION_RECHAZADA, rechazo);
            return;
        }
        sala.put(nombre, buzon);
        publicar(TipoPublicacion.SALA_ACTUALIZADA, estadoSala());
    }

    private void atenderInicio(Publicacion p) {
        if (fachada != null || !sala.containsKey(p.getJugador())) {
            return;
        }
        if (!p.getJugador().equals(anfitrion)) {
            rechazar(p.getJugador(), "Solo el anfitrión puede iniciar la partida");
            return;
        }
        if (sala.size() < MINIMO_JUGADORES) {
            rechazar(p.getJugador(), "Se necesitan al menos " + MINIMO_JUGADORES + " jugadores");
            return;
        }
        List<Jugador> jugadores = new ArrayList<>();
        int id = 1;
        for (String nombre : sala.keySet()) {
            jugadores.add(new Jugador(id++, nombre, null));
        }
        fachada = new FachadaModeloJuego(new Partida(new Tablero(puntosPorLado, puntosPorLado), jugadores));
        publicar(TipoPublicacion.PARTIDA_INICIADA, armarEstado());
    }

    // ===================== turno =====================

    public void atenderSeleccion(Publicacion p) {
        if (!enCurso()) {
            return;
        }
        fachada.seleccionarPunto(p.getFila(), p.getColumna(), p.getJugador());
        publicarResultado(p.getJugador(), TipoPublicacion.SELECCION_VALIDADA);
    }

    public void atenderJugada(Publicacion p) {
        if (!enCurso()) {
            return;
        }
        fachada.jugarLinea(p.getFila(), p.getColumna(), p.getJugador());
        publicarResultado(p.getJugador(), TipoPublicacion.JUGADA_VALIDADA);
    }

    // Si la Partida rechazó el movimiento deja el motivo; si no, lo limpia
    private void publicarResultado(String jugador, TipoPublicacion siValida) {
        boolean rechazada = jugador.equals(fachada.getJugadorRechazado()) && fachada.getMotivoRechazo() != null;
        publicar(rechazada ? TipoPublicacion.JUGADA_RECHAZADA : siValida, armarEstado());
    }

    // ===================== fin =====================

    private void atenderFin(String jugador, boolean abandona) {
        if (fachada == null) {
            if (abandona && sala.remove(jugador) != null) {
                if (jugador.equals(anfitrion)) {
                    EstadoJuego cierre = estadoSala();
                    cierre.setEstado(EstadoPartida.TERMINADA);
                    cierre.setMotivoFin("El anfitrión cerró la sala");
                    publicar(TipoPublicacion.PARTIDA_TERMINADA, cierre);
                } else {
                    publicar(TipoPublicacion.SALA_ACTUALIZADA, estadoSala());
                }
            }
            return;
        }
        if (!enCurso() || !sala.containsKey(jugador)) {
            return;
        }
        if (abandona) {
            fachada.abandonarPartida(jugador);
        } else {
            fachada.solicitarTerminar(jugador);
        }
        publicar(TipoPublicacion.PARTIDA_TERMINADA, armarEstado());
    }

    private void atenderDesconexion(String buzon) {
        for (Map.Entry<String, String> e : sala.entrySet()) {
            if (e.getValue().equals(buzon)) {
                atenderFin(e.getKey(), true);
                return;
            }
        }
    }

    // ===================== estado =====================

    /** Solo LEE el resultado con los get de la fachada y lo empaca (como el Traductor). */
    public EstadoJuego armarEstado() {
        EstadoJuego e = new EstadoJuego();
        e.setFilas(fachada.getFilas());
        e.setColumnas(fachada.getColumnas());
        e.setPuntoSeleccionado(fachada.getPuntoSeleccionado());
        e.setUltimaJugada(fachada.getUltimaJugada());
        e.setJugadorActual(fachada.getJugadorActual());
        e.setJugadores(fachada.getJugadores());
        e.setEstado(fachada.getEstadoPartida());
        e.setMotivoRechazo(fachada.getMotivoRechazo());
        e.setJugadorRechazado(fachada.getJugadorRechazado());
        e.setMotivoFin(fachada.getMotivoFin());
        return e;
    }

    private EstadoJuego estadoSala() {
        EstadoJuego e = new EstadoJuego();
        e.setFilas(puntosPorLado);
        e.setColumnas(puntosPorLado);
        List<Jugador> jugadores = new ArrayList<>();
        int id = 1;
        for (String nombre : sala.keySet()) {
            jugadores.add(new Jugador(id++, nombre, null));
        }
        e.setJugadores(jugadores);
        e.setEstado(EstadoPartida.EN_ESPERA);
        return e;
    }

    private void rechazar(String jugador, String motivo) {
        EstadoJuego e = fachada != null ? armarEstado() : estadoSala();
        e.setJugadorRechazado(jugador);
        e.setMotivoRechazo(motivo);
        publicar(TipoPublicacion.JUGADA_RECHAZADA, e);
    }

    private boolean enCurso() {
        return fachada != null && fachada.getEstadoPartida() == EstadoPartida.EN_CURSO;
    }

    private void publicar(TipoPublicacion tipo, EstadoJuego estado) {
        publicar(tipo.name(), estado.aJSON());
    }
}
