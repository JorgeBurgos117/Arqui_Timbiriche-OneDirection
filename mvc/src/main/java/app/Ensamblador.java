package app;

import blackboard.ControlBlackboard;
import controlador.ControlEjercerTurno;
import controlador.ControlPartida;
import java.lang.reflect.InvocationTargetException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import javax.swing.SwingUtilities;
import juego.conblackboard.ColaEventos;
import juego.conblackboard.ControlModeloJuego;
import juego.conblackboard.FachadaModeloJuego;
import juego.fuentejuego.FuenteModeloJuego;
import juego.fuentejugador.FuenteJugador;
import mensajeria.FactoryMensajeria;
import mensajeria.IFactoryMensajeria;
import mensajeria.IMensajeria;
import mensajeria.Nodo;
import presentacion.modelo.ControlModeloPresentacion;
import presentacion.modelo.FachadaModeloPresentacion;
import presentacion.modelo.ReceptorMovimientos;
import presentacion.modelo.TraductorModeloJuego;
import red.DispatcherFactory;
import red.api.IFactoryRed;
import vista.juego.FrmJuego;
import vista.juego.VistaJugadores;
import vista.juego.VistaTablero;
import vista.sala.FrmSala;
import vista.util.Styles;

/**
 * Arma una instancia del juego. Todas tienen Red -> Mensajería -> FuenteJugador -> Modelo de
 * juego (con Blackboard) -> MVC. El anfitrión además levanta el servidor de mensajería con el
 * Blackboard y la FuenteModeloJuego (las reglas).
 */
public class Ensamblador {

    private static final int MARGEN = 20;
    private static final long ESPERA_CONEXION_MS = 6000;
    private static final String BUZON_MODELO_JUEGO = "modelo-juego";

    private final IFactoryRed red = new DispatcherFactory();
    private final IFactoryMensajeria fabricaMensajeria = new FactoryMensajeria();
    private Configuracion config;
    private ControlBlackboard blackboard;

    public void ensamblar(Configuracion config) {
        this.config = config;
        if (config.esAnfitrion()) {
            ensamblarAnfitrion();
        }

        // Modelo de juego del jugador (con Blackboard)
        ColaEventos cola = new ColaEventos();
        String buzon = "jugador-" + config.nombre() + "-" + UUID.randomUUID().toString().substring(0, 6);
        FuenteJugador fuente = new FuenteJugador(buzon, crearMensajeriaCliente(), config.nombre(), cola);
        FachadaModeloJuego modeloJuego = new FachadaModeloJuego(new ControlModeloJuego(fuente, cola), cola);

        enEDT(() -> ensamblarMVC(modeloJuego));

        fuente.registrarse();   // al confirmarse, la fuente pide unirse a la partida
        if (!fuente.esperarRegistro(ESPERA_CONEXION_MS)) {
            throw new IllegalStateException("No se pudo conectar con la partida en "
                    + config.ipAnfitrion() + ":" + config.puerto()
                    + ".\nRevisa la IP, el puerto y que el firewall permita a Java.");
        }
    }

    private void ensamblarAnfitrion() {
        IMensajeria servidor = fabricaMensajeria.crearMensajeriaServidor(red, "127.0.0.1", config.puerto());
        blackboard = new ControlBlackboard(servidor);

        FuenteModeloJuego reglas = new FuenteModeloJuego(BUZON_MODELO_JUEGO, crearMensajeriaCliente(),
                config.nombre(), config.puntosPorLado(), config.maximoJugadores());
        reglas.registrarse();
        // Las reglas deben estar en el Blackboard antes de que llegue cualquier jugador
        if (!reglas.esperarRegistro(ESPERA_CONEXION_MS)) {
            throw new IllegalStateException("No se pudo iniciar el Blackboard en el puerto " + config.puerto());
        }
    }

    private IMensajeria crearMensajeriaCliente() {
        String ip = config.ipAnfitrion();
        return fabricaMensajeria.crearMensajeriaCliente(red, Nodo.ipLocalHacia(ip), 0, new Nodo(ip, config.puerto()));
    }

    private void ensamblarMVC(FachadaModeloJuego modeloJuego) {
        String jugadorLocal = config.nombre();

        // Modelo de Presentación
        TraductorModeloJuego traductor = new TraductorModeloJuego(Styles.LADO_AREA_TABLERO, MARGEN);
        ReceptorMovimientos receptor = new ReceptorMovimientos(modeloJuego, traductor, jugadorLocal);
        modeloJuego.agregarObservador(receptor);
        ControlModeloPresentacion controlMP =
                new ControlModeloPresentacion(modeloJuego, modeloJuego, traductor, jugadorLocal);
        FachadaModeloPresentacion modeloPresentacion = new FachadaModeloPresentacion(controlMP, receptor);

        // Controladores y vistas
        ControlEjercerTurno control = new ControlEjercerTurno(modeloPresentacion);
        ControlPartida controlPartida = new ControlPartida(modeloPresentacion, this::cerrar);
        VistaTablero vistaTablero = new VistaTablero(modeloPresentacion, Styles.LADO_AREA_TABLERO,
                traductor.getTamanoCelda());
        vistaTablero.setControlador(control);
        VistaJugadores vistaJugadores = new VistaJugadores(modeloPresentacion);
        FrmJuego frmJuego = new FrmJuego(jugadorLocal, vistaTablero, vistaJugadores, controlPartida);
        FrmSala frmSala = new FrmSala(modeloPresentacion, controlPartida, jugadorLocal,
                config.esAnfitrion(), datosConexion(), frmJuego::mostrar);

        modeloPresentacion.agregarObservador(frmSala);   // la sala primero: al iniciar abre FrmJuego
        modeloPresentacion.agregarObservador(vistaTablero);
        modeloPresentacion.agregarObservador(vistaJugadores);
        frmSala.setVisible(true);
    }

    /** Da tiempo a que salgan los últimos mensajes (el anfitrión además reparte el aviso de fin). */
    public void cerrar() {
        new Thread(() -> {
            dormir(config.esAnfitrion() ? 1500 : 500);
            fabricaMensajeria.detener();
            red.detener();
            System.exit(0);
        }, "cierre").start();
    }

    private String datosConexion() {
        if (!config.esAnfitrion()) {
            return "Conectado a " + config.ipAnfitrion() + ":" + config.puerto();
        }
        List<String> ips = ipsLocales();
        return "Para unirse: IP " + (ips.isEmpty() ? "localhost" : String.join(" / ", ips))
                + "  ·  puerto " + config.puerto();
    }

    /** IPv4 de las tarjetas de red activas (la que se le da a los demás jugadores). */
    public static List<String> ipsLocales() {
        List<String> ips = new ArrayList<>();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (ni.isUp() && !ni.isLoopback() && !ni.isVirtual()) {
                    for (InetAddress dir : Collections.list(ni.getInetAddresses())) {
                        if (dir instanceof Inet4Address) {
                            ips.add(dir.getHostAddress());
                        }
                    }
                }
            }
        } catch (SocketException ignorada) {
        }
        return ips;
    }

    private static void enEDT(Runnable r) {
        try {
            SwingUtilities.invokeAndWait(r);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (InvocationTargetException e) {
            throw new IllegalStateException(e.getCause());
        }
    }

    private static void dormir(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
