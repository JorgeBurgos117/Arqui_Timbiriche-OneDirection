package blackboard;

/** Acciones que viajan (en JSON) entre las fuentes de conocimiento y el Blackboard. */
public final class Protocolo {

    private Protocolo() {
    }

    public static final String ACCION = "accion";

    // fuente -> blackboard
    public static final String REGISTRAR = "registrar";
    public static final String ABANDONAR = "abandonar";
    public static final String PUBLICAR = "publicar";
    public static final String RECUPERAR = "recuperar";

    // blackboard -> fuente
    public static final String REGISTRADA = "registrada";
    public static final String AVISO = "aviso";
    public static final String ENTRADA = "entrada";
    public static final String LATIDO = "latido";

    // Entrada que publica el propio Blackboard cuando una fuente deja de contestar
    public static final String FUENTE_BLACKBOARD = "blackboard";
    public static final String FUENTE_ELIMINADA = "FUENTE_ELIMINADA";
}
