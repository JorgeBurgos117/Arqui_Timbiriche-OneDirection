package red;

import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.logging.Level;
import java.util.logging.Logger;
import red.api.IDispatcher;

// Cola de salida: enviar() solo encola; un hilo manda los paquetes en orden y reintenta si fallan.
public class Dispatcher implements IDispatcher {

    private static final Logger LOG = Logger.getLogger(Dispatcher.class.getName());
    private static final Paquete FIN = new Paquete("", "", 0);

    private final BlockingQueue<Paquete> cola = new LinkedBlockingQueue<>();
    private ClienteTCP clienteTCP;
    private int reintentos = 2;
    private long esperaEntreReintentosMs = 300;
    private Thread hilo;
    private volatile boolean activo;

    public void setClienteTCP(ClienteTCP clienteTCP) {
        this.clienteTCP = clienteTCP;
    }

    public void setReintentos(int reintentos) {
        this.reintentos = Math.max(0, reintentos);
    }

    @Override
    public void enviar(String mensaje, String ip, int puerto) {
        if (mensaje == null) {
            throw new IllegalArgumentException("El mensaje no puede ser nulo");
        }
        if (ip == null || ip.isBlank() || puerto <= 0 || puerto > 65535) {
            throw new IllegalArgumentException("Destino inválido: " + ip + ":" + puerto);
        }
        if (!activo) {
            throw new IllegalStateException("El Dispatcher no está iniciado");
        }
        cola.offer(new Paquete(mensaje, ip, puerto));
    }

    public synchronized void iniciar() {
        if (clienteTCP == null) {
            throw new IllegalStateException("Falta el cliente TCP (setClienteTCP)");
        }
        if (activo) {
            return;
        }
        activo = true;
        hilo = new Thread(this::procesarCola, "red-dispatcher");
        hilo.setDaemon(true);
        hilo.start();
    }

    // Termina de mandar lo que ya estaba en la cola antes de detenerse
    public synchronized void detener() {
        if (!activo) {
            return;
        }
        activo = false;
        cola.offer(FIN);
        try {
            hilo.join(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void procesarCola() {
        try {
            while (true) {
                Paquete paquete = cola.take();
                if (paquete == FIN) {
                    return;
                }
                enviarConReintentos(paquete);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void enviarConReintentos(Paquete paquete) throws InterruptedException {
        for (int intento = 0; ; intento++) {
            try {
                clienteTCP.enviar(paquete);
                return;
            } catch (IOException | RuntimeException e) {
                if (intento >= reintentos) {
                    LOG.log(Level.WARNING, "No se pudo enviar a {0}:{1}: {2}",
                            new Object[]{paquete.ip(), paquete.puerto(), e.getMessage()});
                    return;
                }
                Thread.sleep(esperaEntreReintentosMs);
            }
        }
    }
}
