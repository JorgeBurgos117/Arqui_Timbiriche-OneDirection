package juego.modelo;

public interface IOperacionesModeloJuego {

    void seleccionarPunto(int fila, int columna, String nombreJugador);
    void jugarLinea(int fila, int columna, String nombreJugador);
    void solicitarInicio(String nombreJugador);
    void solicitarTerminar(String nombreJugador);
    void abandonarPartida(String nombreJugador);
}
