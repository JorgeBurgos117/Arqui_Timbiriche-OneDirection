package red;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

// Conexión intermitente: abre el socket, manda un mensaje enmarcado y lo cierra.
public class ClienteTCP {

    public static final int TIMEOUT_CONEXION_MS = 3000;

    public void enviar(Paquete paquete) throws IOException {
        byte[] bytes = paquete.mensaje().getBytes(StandardCharsets.UTF_8);
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(paquete.ip(), paquete.puerto()), TIMEOUT_CONEXION_MS);
            new LengthFramer(null).frameMsg(bytes, socket.getOutputStream());
            socket.shutdownOutput();
        }
    }
}
