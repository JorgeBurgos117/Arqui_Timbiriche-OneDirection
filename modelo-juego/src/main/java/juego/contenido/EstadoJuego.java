package juego.contenido;

import blackboard.Json;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import juego.objetosNegocio.Cuadro;
import juego.objetosNegocio.EstadoPartida;
import juego.objetosNegocio.Jugada;
import juego.objetosNegocio.Jugador;
import juego.objetosNegocio.Linea;
import juego.objetosNegocio.Punto;
import juego.objetosNegocio.PuntoSeleccionado;

/**
 * Lo que contesta el modelo de juego del anfitrión: solo lo nuevo (selección, última jugada,
 * turno, jugadores...), nunca el tablero completo. Viaja en JSON dentro de una Entrada.
 */
public class EstadoJuego {

    private int filas;
    private int columnas;
    private PuntoSeleccionado puntoSeleccionado;
    private Jugada ultimaJugada;
    private Jugador jugadorActual;
    private List<Jugador> jugadores = List.of();
    private EstadoPartida estado = EstadoPartida.EN_ESPERA;
    private String motivoRechazo;
    private String jugadorRechazado;
    private String motivoFin;

    /** Copia con un rechazo (lo usa el cliente cuando ni siquiera pudo enviar el movimiento). */
    public static EstadoJuego conRechazo(EstadoJuego base, String jugador, String motivo) {
        EstadoJuego e = base == null ? new EstadoJuego() : deJSON(base.aJSON());
        e.setJugadorRechazado(jugador);
        e.setMotivoRechazo(motivo);
        return e;
    }

    public String aJSON() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("filas", filas);
        m.put("columnas", columnas);
        m.put("estado", estado);
        m.put("motivoRechazo", motivoRechazo);
        m.put("jugadorRechazado", jugadorRechazado);
        m.put("motivoFin", motivoFin);
        m.put("jugadorActual", jugadorActual == null ? null : jugadorActual.getId());

        List<Object> lista = new ArrayList<>();
        for (Jugador j : jugadores) {
            Map<String, Object> jm = new LinkedHashMap<>();
            jm.put("id", j.getId());
            jm.put("nombre", j.getNombre());
            jm.put("avatar", j.getAvatar());
            jm.put("puntaje", j.getPuntaje());
            lista.add(jm);
        }
        m.put("jugadores", lista);

        if (puntoSeleccionado != null) {
            Map<String, Object> sel = new LinkedHashMap<>();
            sel.put("punto", punto(puntoSeleccionado.getPunto()));
            List<Object> posibles = new ArrayList<>();
            for (Punto p : puntoSeleccionado.getPosibles()) {
                posibles.add(punto(p));
            }
            sel.put("posibles", posibles);
            m.put("puntoSeleccionado", sel);
        }

        if (ultimaJugada != null) {
            Map<String, Object> jug = new LinkedHashMap<>();
            jug.put("jugador", ultimaJugada.getJugador().getId());
            jug.put("punto1", punto(ultimaJugada.getLinea().getPunto1()));
            jug.put("punto2", punto(ultimaJugada.getLinea().getPunto2()));
            List<Object> cuadros = new ArrayList<>();
            for (Cuadro c : ultimaJugada.getCuadrosCompletados()) {
                cuadros.add(List.of(c.getFila(), c.getColumna()));
            }
            jug.put("cuadros", cuadros);
            m.put("ultimaJugada", jug);
        }
        return Json.escribir(m);
    }

    public static EstadoJuego deJSON(String json) {
        Map<String, Object> m = Json.leerObjeto(json);
        EstadoJuego e = new EstadoJuego();
        e.filas = Json.entero(m, "filas");
        e.columnas = Json.entero(m, "columnas");
        e.estado = EstadoPartida.valueOf(Json.texto(m, "estado"));
        e.motivoRechazo = Json.texto(m, "motivoRechazo");
        e.jugadorRechazado = Json.texto(m, "jugadorRechazado");
        e.motivoFin = Json.texto(m, "motivoFin");

        List<Jugador> jugadores = new ArrayList<>();
        for (Object o : Json.lista(m, "jugadores")) {
            @SuppressWarnings("unchecked")
            Map<String, Object> jm = (Map<String, Object>) o;
            Jugador j = new Jugador(Json.entero(jm, "id"), Json.texto(jm, "nombre"), Json.texto(jm, "avatar"));
            j.agregarPuntaje(Json.entero(jm, "puntaje"));
            jugadores.add(j);
        }
        e.jugadores = List.copyOf(jugadores);
        e.jugadorActual = buscar(jugadores, m.get("jugadorActual"));

        Map<String, Object> sel = Json.objeto(m, "puntoSeleccionado");
        if (sel != null) {
            List<Punto> posibles = new ArrayList<>();
            for (Object p : Json.lista(sel, "posibles")) {
                posibles.add(punto(p));
            }
            e.puntoSeleccionado = new PuntoSeleccionado(punto(sel.get("punto")), posibles);
        }

        Map<String, Object> jug = Json.objeto(m, "ultimaJugada");
        if (jug != null) {
            Jugador autor = buscar(jugadores, jug.get("jugador"));
            Linea linea = new Linea(punto(jug.get("punto1")), punto(jug.get("punto2")), autor);
            List<Cuadro> cuadros = new ArrayList<>();
            for (Object c : Json.lista(jug, "cuadros")) {
                Punto esquina = punto(c);
                Cuadro cuadro = new Cuadro(esquina.getFila(), esquina.getColumna());
                cuadro.reclamar(autor);
                cuadros.add(cuadro);
            }
            e.ultimaJugada = new Jugada(autor, linea, cuadros);
        }
        return e;
    }

    private static List<Integer> punto(Punto p) {
        return List.of(p.getFila(), p.getColumna());
    }

    private static Punto punto(Object valor) {
        List<?> par = (List<?>) valor;
        return new Punto(((Number) par.get(0)).intValue(), ((Number) par.get(1)).intValue());
    }

    private static Jugador buscar(List<Jugador> jugadores, Object id) {
        if (!(id instanceof Number n)) {
            return null;
        }
        for (Jugador j : jugadores) {
            if (j.getId() == n.intValue()) {
                return j;
            }
        }
        return null;
    }

    public int getFilas() {
        return filas;
    }

    public void setFilas(int filas) {
        this.filas = filas;
    }

    public int getColumnas() {
        return columnas;
    }

    public void setColumnas(int columnas) {
        this.columnas = columnas;
    }

    public PuntoSeleccionado getPuntoSeleccionado() {
        return puntoSeleccionado;
    }

    public void setPuntoSeleccionado(PuntoSeleccionado puntoSeleccionado) {
        this.puntoSeleccionado = puntoSeleccionado;
    }

    public Jugada getUltimaJugada() {
        return ultimaJugada;
    }

    public void setUltimaJugada(Jugada ultimaJugada) {
        this.ultimaJugada = ultimaJugada;
    }

    public Jugador getJugadorActual() {
        return jugadorActual;
    }

    public void setJugadorActual(Jugador jugadorActual) {
        this.jugadorActual = jugadorActual;
    }

    public List<Jugador> getJugadores() {
        return jugadores;
    }

    public void setJugadores(List<Jugador> jugadores) {
        this.jugadores = List.copyOf(jugadores);
    }

    public EstadoPartida getEstado() {
        return estado;
    }

    public void setEstado(EstadoPartida estado) {
        this.estado = estado;
    }

    public String getMotivoRechazo() {
        return motivoRechazo;
    }

    public void setMotivoRechazo(String motivoRechazo) {
        this.motivoRechazo = motivoRechazo;
    }

    public String getJugadorRechazado() {
        return jugadorRechazado;
    }

    public void setJugadorRechazado(String jugadorRechazado) {
        this.jugadorRechazado = jugadorRechazado;
    }

    public String getMotivoFin() {
        return motivoFin;
    }

    public void setMotivoFin(String motivoFin) {
        this.motivoFin = motivoFin;
    }
}
