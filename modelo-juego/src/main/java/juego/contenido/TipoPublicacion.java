package juego.contenido;

/** Etiquetas de las Entradas del juego. Las *_PENDIENTE las publica FuenteJugador; el resto, FuenteModeloJuego. */
public enum TipoPublicacion {
    UNION_PENDIENTE,
    INICIO_PENDIENTE,
    SELECCION_PENDIENTE,
    JUGADA_PENDIENTE,
    TERMINO_PENDIENTE,
    ABANDONO_PENDIENTE,

    SALA_ACTUALIZADA,
    UNION_RECHAZADA,
    PARTIDA_INICIADA,
    SELECCION_VALIDADA,
    JUGADA_VALIDADA,
    JUGADA_RECHAZADA,
    PARTIDA_TERMINADA;

    /** null si la etiqueta no es del juego (por ejemplo las del propio Blackboard). */
    public static TipoPublicacion de(String tipo) {
        for (TipoPublicacion t : values()) {
            if (t.name().equals(tipo)) {
                return t;
            }
        }
        return null;
    }
}
