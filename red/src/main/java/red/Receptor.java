package red;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.logging.Level;
import java.util.logging.Logger;
import red.api.IReceptorExterno;

// Cola de entrada: un solo hilo entrega los textos a la aplicación en orden de llegada.
public class Receptor {

    private static final Logger LOG = Logger.getLogger(Receptor.class.getName());
    private static final String FIN = new String("FIN");

    private final BlockingQueue<String> cola = new LinkedBlockingQueue<>();
    private IReceptorExterno receptorExterno;
    private Thread hilo;
    private volatile boolean activo;

    public void setReceptorExterno(IReceptorExterno receptorExterno) {
        this.receptorExterno = receptorExterno;
    }

    public void encolar(String mensaje) {
        if (mensaje != null && activo) {
            cola.offer(mensaje);
        }
    }

    public synchronized void iniciar() {
        if (receptorExterno == null) {
            throw new IllegalStateException("Falta el receptor externo (setReceptorExterno)");
        }
        if (activo) {
            return;
        }
        activo = true;
        hilo = new Thread(this::procesarCola, "red-receptor");
        hilo.setDaemon(true);
        hilo.start();
    }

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

    @SuppressWarnings("StringEquality")
    private void procesarCola() {
        try {
            while (true) {
                String mensaje = cola.take();
                if (mensaje == FIN) {
                    return;
                }
                try {
                    receptorExterno.recibir(mensaje);
                } catch (RuntimeException e) {
                    LOG.log(Level.WARNING, "Error al entregar [" + mensaje + "]", e);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
