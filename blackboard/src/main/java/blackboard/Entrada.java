package blackboard;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lo único que maneja el Blackboard: quién publicó, la etiqueta (tipo) y el contenido en JSON.
 * El Blackboard nunca abre el contenido. El id lo pone el Blackboard al publicar.
 */
public class Entrada {

    private final String fuente;
    private final String tipo;
    private final String contenido;
    private long id;

    public Entrada(String fuente, String tipo, String contenido) {
        this.fuente = fuente;
        this.tipo = tipo;
        this.contenido = contenido;
    }

    public String getFuente() {
        return fuente;
    }

    public String getTipo() {
        return tipo;
    }

    public String getContenido() {
        return contenido;
    }

    public long getId() {
        return id;
    }

    void setId(long id) {
        this.id = id;
    }

    Map<String, Object> aMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("fuente", fuente);
        m.put("tipo", tipo);
        m.put("contenido", contenido);
        return m;
    }

    public static Entrada deMapa(Map<String, Object> m) {
        Entrada e = new Entrada(Json.texto(m, "fuente"), Json.texto(m, "tipo"), Json.texto(m, "contenido"));
        e.setId(Json.largo(m, "id"));
        return e;
    }

    @Override
    public String toString() {
        return "#" + id + " " + tipo + " de " + fuente;
    }
}
