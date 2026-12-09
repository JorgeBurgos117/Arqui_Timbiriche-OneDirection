package app;

/** Lo que se elige al abrir el juego (casos de uso Configurar partida / Unirse a partida). */
public record Configuracion(String nombre, boolean esAnfitrion, String ipAnfitrion, int puerto,
                            int puntosPorLado, int maximoJugadores) {
}
