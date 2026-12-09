package juego.contenido;

import blackboard.Json;
import java.util.LinkedHashMap;
import java.util.Map;

/** Lo que pide un jugador: quién es y en qué punto hizo clic (fila/columna = -1 si no aplica). */
public class Publicacion {

    private final String jugador;
    private final int fila;
    private final int columna;

    public Publicacion(String jugador, int fila, int columna) {
        this.jugador = jugador;
        this.fila = fila;
        this.columna = columna;
    }

    public Publicacion(String jugador) {
        this(jugador, -1, -1);
    }

    public String getJugador() {
        return jugador;
    }

    public int getFila() {
        return fila;
    }

    public int getColumna() {
        return columna;
    }

    public String aJSON() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("jugador", jugador);
        m.put("fila", fila);
        m.put("columna", columna);
        return Json.escribir(m);
    }

    public static Publicacion deJSON(String json) {
        Map<String, Object> m = Json.leerObjeto(json);
        return new Publicacion(Json.texto(m, "jugador"), Json.entero(m, "fila"), Json.entero(m, "columna"));
    }
}
