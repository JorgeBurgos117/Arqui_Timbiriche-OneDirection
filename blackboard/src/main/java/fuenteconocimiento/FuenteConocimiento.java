package fuenteconocimiento;

import blackboard.Entrada;
import blackboard.Json;
import blackboard.Protocolo;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import mensajeria.IMensajeAdmon;
import mensajeria.IMensajeApp;
import mensajeria.IMensajeria;
import mensajeria.IReceptorMensajes;

/**
 * La parte "de abajo" de cada fuente: solo sabe hablar con el Blackboard por la mensajería
 * (registrarse, abandonar, publicar, recuperarUltimo, recibir). Las hijas deciden en
 * leInteresa() qué avisos les sirven y en procesar() qué hacer con la Entrada.
 */
public abstract class FuenteConocimiento implements IReceptorMensajes {

    // El Blackboard vive en el buzón del servidor de mensajería
    private static final String BLACKBOARD = IMensajeAdmon.SERVIDOR;

    protected final IMensajeria mensajeria;
    protected final String nombre;
    private final CountDownLatch registrada = new CountDownLatch(1);
    private volatile long ultimoAviso;

    protected FuenteConocimiento(String nombre, IMensajeria mensajeria) {
        this.nombre = nombre;
        this.mensajeria = mensajeria;
        mensajeria.setReceptor(this);
    }

    /** Abre el buzón en la mensajería; al confirmarse se registra con el Blackboard. */
    public void registrarse() {
        mensajeria.registrar(nombre);
    }

    public boolean esperarRegistro(long milisegundos) {
        try {
            return registrada.await(milisegundos, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public void abandonar() {
        enviar(Protocolo.ABANDONAR, null);
        mensajeria.darseDeBaja();
    }

    public void publicar(String tipo, String contenido) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("tipo", tipo);
        datos.put("contenido", contenido);
        enviar(Protocolo.PUBLICAR, datos);
    }

    public void recuperarUltimo() {
        enviar(Protocolo.RECUPERAR, Map.of("id", ultimoAviso));
    }

    @Override
    public void recibir(IMensajeApp mensaje) {
        try {
            Map<String, Object> datos = Json.leerObjeto(mensaje.getContenido());
            switch (String.valueOf(Json.texto(datos, Protocolo.ACCION))) {
                case Protocolo.REGISTRADA -> {
                    if (registrada.getCount() > 0) {
                        registrada.countDown();
                        alRegistrarse();
                    }
                }
                case Protocolo.AVISO -> {
                    if (leInteresa(Json.texto(datos, "tipo"))) {
                        ultimoAviso = Json.largo(datos, "id");
                        recuperarUltimo();
                    }
                }
                case Protocolo.ENTRADA -> procesar(Entrada.deMapa(datos));
                default -> { }
            }
        } catch (RuntimeException e) {
            System.err.println("[" + nombre + "] Error al procesar: " + e);
            e.printStackTrace();
        }
    }

    @Override
    public void estadoBuzon(boolean activo) {
        if (activo) {
            enviar(Protocolo.REGISTRAR, null);
        }
    }

    public String getNombre() {
        return nombre;
    }

    /** Se llama una vez, cuando el Blackboard ya tiene registrada a la fuente. */
    protected void alRegistrarse() {
    }

    protected abstract boolean leInteresa(String tipo);

    public abstract void procesar(Entrada entrada);

    private void enviar(String accion, Map<String, Object> extra) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put(Protocolo.ACCION, accion);
        datos.put("fuente", nombre);
        if (extra != null) {
            datos.putAll(extra);
        }
        IMensajeApp m = mensajeria.crearMensaje();
        m.setDestinatario(BLACKBOARD);
        m.setContenido(Json.escribir(datos));
        mensajeria.enviar(m);
    }
}
