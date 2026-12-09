package blackboard;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import mensajeria.DestinoNoEncontradoException;
import mensajeria.IMensajeApp;
import mensajeria.IMensajeria;
import mensajeria.IReceptorMensajes;

/**
 * Controla el pizarrón. Recibe las Entradas de las fuentes, guarda la última y avisa a TODAS
 * las fuentes solo con la etiqueta (tipo). La que le interesa pide la entrada completa.
 */
public class ControlBlackboard implements IReceptorMensajes {

    private static final long INTERVALO_LATIDO_MS = 3000;

    private final List<String> fuentes = new CopyOnWriteArrayList<>();
    private final IMensajeria mensajeria;
    private final Pizarron pizarron = new Pizarron();
    private long secuencia;

    public ControlBlackboard(IMensajeria mensajeria) {
        this.mensajeria = mensajeria;
        mensajeria.setReceptor(this);

        // Revisa seguido si alguna fuente ya no está, aunque nadie publique nada
        ScheduledExecutorService latido = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread hilo = new Thread(r, "blackboard-latido");
            hilo.setDaemon(true);
            return hilo;
        });
        latido.scheduleAtFixedRate(() -> {
            try {
                verificarFuentes();
            } catch (RuntimeException e) {
                System.err.println("[blackboard] Error al verificar fuentes: " + e);
            }
        }, INTERVALO_LATIDO_MS, INTERVALO_LATIDO_MS, TimeUnit.MILLISECONDS);
    }

    @Override
    public synchronized void recibir(IMensajeApp mensaje) {
        Map<String, Object> datos;
        try {
            datos = Json.leerObjeto(mensaje.getContenido());
        } catch (IllegalArgumentException e) {
            System.err.println("[blackboard] Mensaje ignorado: " + e.getMessage());
            return;
        }
        String fuente = Json.texto(datos, "fuente");
        switch (String.valueOf(Json.texto(datos, Protocolo.ACCION))) {
            case Protocolo.REGISTRAR -> registrarFuente(fuente);
            case Protocolo.ABANDONAR -> eliminarFuente(fuente);
            case Protocolo.PUBLICAR -> publicar(new Entrada(fuente,
                    Json.texto(datos, "tipo"), Json.texto(datos, "contenido")));
            case Protocolo.RECUPERAR -> obtenerUltimo(fuente, Json.largo(datos, "id"));
            default -> System.err.println("[blackboard] Acción desconocida de " + fuente);
        }
    }

    public synchronized void registrarFuente(String nombre) {
        if (nombre == null) {
            return;
        }
        if (!fuentes.contains(nombre)) {
            fuentes.add(nombre);
        }
        enviar(nombre, Map.of(Protocolo.ACCION, Protocolo.REGISTRADA));
    }

    public synchronized void eliminarFuente(String nombre) {
        fuentes.remove(nombre);
    }

    public synchronized void publicar(Entrada entrada) {
        entrada.setId(++secuencia);
        pizarron.setUltima(entrada);
        notificarFuentes(entrada.getTipo());
    }

    public synchronized void obtenerUltimo(String fuente) {
        obtenerUltimo(fuente, 0);
    }

    // id = la entrada del aviso que recibió la fuente (0 = la última del pizarrón)
    private void obtenerUltimo(String fuente, long id) {
        Entrada entrada = id > 0 ? pizarron.buscar(id) : pizarron.getUltima();
        if (entrada == null || !fuentes.contains(fuente)) {
            return;
        }
        Map<String, Object> datos = entrada.aMapa();
        datos.put(Protocolo.ACCION, Protocolo.ENTRADA);
        enviar(fuente, datos);
    }

    public synchronized void notificarFuentes(String tipo) {
        Map<String, Object> aviso = new LinkedHashMap<>();
        aviso.put(Protocolo.ACCION, Protocolo.AVISO);
        aviso.put("tipo", tipo);
        aviso.put("id", secuencia);

        avisarATodas(aviso);
    }

    public synchronized void verificarFuentes() {
        avisarATodas(Map.of(Protocolo.ACCION, Protocolo.LATIDO));
    }

    private void avisarATodas(Map<String, Object> datos) {
        List<String> perdidas = new ArrayList<>();
        for (String fuente : fuentes) {
            if (!enviar(fuente, datos)) {
                perdidas.add(fuente);
            }
        }
        // Si la mensajería ya dio de baja a una fuente (dejó de hacer ping), se avisa a las demás
        for (String perdida : perdidas) {
            eliminarFuente(perdida);
            publicar(new Entrada(Protocolo.FUENTE_BLACKBOARD, Protocolo.FUENTE_ELIMINADA,
                    Json.escribir(Map.of("fuente", perdida))));
        }
    }

    @Override
    public void estadoBuzon(boolean activo) {
        // El Blackboard usa el buzón del servidor de mensajería: siempre está activo
    }

    public List<String> getFuentes() {
        return List.copyOf(fuentes);
    }

    private boolean enviar(String destino, Map<String, Object> datos) {
        IMensajeApp m = mensajeria.crearMensaje();
        m.setDestinatario(destino);
        m.setContenido(Json.escribir(datos));
        try {
            mensajeria.enviar(m);
            return true;
        } catch (DestinoNoEncontradoException e) {
            return false;
        }
    }
}
