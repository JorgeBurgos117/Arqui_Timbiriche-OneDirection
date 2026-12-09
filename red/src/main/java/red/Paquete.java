package red;

public record Paquete(String mensaje, String ip, int puerto) {

    @Override
    public String toString() {
        return ip + ":" + puerto + " [" + mensaje + "]";
    }
}
