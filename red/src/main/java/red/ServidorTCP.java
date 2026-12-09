package red;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;

// Escucha en un puerto y encola en el Receptor cada mensaje que llega.
// Atiende una conexión a la vez para respetar el orden de llegada.
public class ServidorTCP {

    private static final Logger LOG = Logger.getLogger(ServidorTCP.class.getName());
    public static final int TIMEOUT_LECTURA_MS = 5000;

    private int puerto;
    private Receptor receptor;
    private ServerSocket servidor;
    private Thread hilo;

    public void setPuerto(int puerto) {
        this.puerto = puerto;
    }

    public void setReceptor(Receptor receptor) {
        this.receptor = receptor;
    }

    public int getPuerto() {
        return servidor == null ? puerto : servidor.getLocalPort();
    }

    public synchronized void iniciar() throws IOException {
        if (receptor == null) {
            throw new IllegalStateException("Falta el receptor (setReceptor)");
        }
        if (servidor != null) {
            return;
        }
        servidor = new ServerSocket();
        servidor.setReuseAddress(true);
        servidor.bind(new InetSocketAddress(puerto));
        ServerSocket ss = servidor;
        hilo = new Thread(() -> aceptarConexiones(ss), "red-servidor-" + getPuerto());
        hilo.setDaemon(true);
        hilo.start();
    }

    public synchronized void detener() {
        if (servidor == null) {
            return;
        }
        try {
            servidor.close();
        } catch (IOException e) {
            LOG.log(Level.FINE, "Error al cerrar el servidor", e);
        }
        try {
            hilo.join(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        servidor = null;
    }

    private void aceptarConexiones(ServerSocket ss) {
        while (!ss.isClosed()) {
            try (Socket conexion = ss.accept()) {
                conexion.setSoTimeout(TIMEOUT_LECTURA_MS);
                atender(conexion);
            } catch (SocketException e) {
                if (!ss.isClosed()) {
                    LOG.log(Level.WARNING, "Error de conexión en el puerto " + ss.getLocalPort(), e);
                }
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Mensaje incompleto en el puerto {0}: {1}",
                        new Object[]{ss.getLocalPort(), e.getMessage()});
            }
        }
    }

    private void atender(Socket conexion) throws IOException {
        LengthFramer framer = new LengthFramer(conexion.getInputStream());
        byte[] bytes;
        while ((bytes = framer.nextMsg()) != null) {
            receptor.encolar(new String(bytes, StandardCharsets.UTF_8));
        }
    }
}
