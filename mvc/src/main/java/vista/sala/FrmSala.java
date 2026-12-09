package vista.sala;

import controlador.ControlPartida;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;
import presentacion.dtos.JugadorDTO;
import presentacion.modelo.EventoPresentacion;
import presentacion.modelo.IConsultaModeloPresentacion;
import presentacion.modelo.IObservadorPresentacion;
import vista.util.Styles;

/** Sala de espera: muestra quién se ha unido; el anfitrión decide cuándo iniciar. */
public class FrmSala extends JFrame implements IObservadorPresentacion {

    private static final int MINIMO_JUGADORES = 2;

    private final IConsultaModeloPresentacion modelo;
    private final ControlPartida control;
    private final String nombreJugador;
    private final boolean esAnfitrion;
    private final Runnable alIniciar;

    private final DefaultListModel<JugadorDTO> lista = new DefaultListModel<>();
    private final JLabel lblEstado = new JLabel("Conectando con la partida...");
    private final JButton btnIniciar = new JButton("Iniciar partida");

    public FrmSala(IConsultaModeloPresentacion modelo, ControlPartida control, String nombreJugador,
                   boolean esAnfitrion, String datosConexion, Runnable alIniciar) {
        super(Styles.TITULO_VENTANA + " - Sala de espera");
        this.modelo = modelo;
        this.control = control;
        this.nombreJugador = nombreJugador;
        this.esAnfitrion = esAnfitrion;
        this.alIniciar = alIniciar;

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                setVisible(false);
                control.abandonarPartida();
            }
        });

        JPanel contenido = new JPanel(new BorderLayout(0, 14));
        contenido.setBackground(Styles.COLOR_FONDO);
        contenido.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JLabel titulo = new JLabel("Sala de espera");
        titulo.setFont(Styles.FUENTE_TITULO_MENU.deriveFont(28f));
        lblEstado.setFont(Styles.FUENTE_SUBTITULO_MENU);
        lblEstado.setForeground(Styles.COLOR_TEXTO_SECUNDARIO);
        JPanel encabezado = new JPanel();
        encabezado.setOpaque(false);
        encabezado.setLayout(new BoxLayout(encabezado, BoxLayout.Y_AXIS));
        encabezado.add(titulo);
        encabezado.add(Box.createVerticalStrut(4));
        encabezado.add(lblEstado);
        contenido.add(encabezado, BorderLayout.NORTH);

        JList<JugadorDTO> jlJugadores = new JList<>(lista);
        jlJugadores.setCellRenderer(new RenderJugador());
        jlJugadores.setFocusable(false);
        JScrollPane scroll = new JScrollPane(jlJugadores);
        scroll.setPreferredSize(new Dimension(340, 190));
        contenido.add(scroll, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(0, 10));
        pie.setOpaque(false);
        JLabel lblConexion = new JLabel(datosConexion);
        lblConexion.setFont(Styles.FUENTE_NOTA_MENU);
        lblConexion.setForeground(Styles.COLOR_TEXTO_SECUNDARIO);
        pie.add(lblConexion, BorderLayout.NORTH);
        if (esAnfitrion) {
            btnIniciar.setFont(Styles.FUENTE_BOTON);
            btnIniciar.setEnabled(false);
            btnIniciar.addActionListener(e -> control.solicitarInicio());
            pie.add(btnIniciar, BorderLayout.CENTER);
        }
        contenido.add(pie, BorderLayout.SOUTH);

        setContentPane(contenido);
        pack();
        setLocationRelativeTo(null);
    }

    @Override
    public void actualizar(EventoPresentacion evento) {
        switch (evento) {
            case SALA_ACTUALIZADA -> pintarSala(modelo.getJugadores());
            case ADVERTENCIA -> {
                if (isShowing()) {
                    JOptionPane.showMessageDialog(this, modelo.getMensajeAdvertencia(),
                            Styles.TITULO_VENTANA, JOptionPane.WARNING_MESSAGE);
                }
            }
            case UNION_RECHAZADA -> {
                JOptionPane.showMessageDialog(this, "No pudiste unirte a la partida:\n" + modelo.getMensajeAdvertencia(),
                        Styles.TITULO_VENTANA, JOptionPane.ERROR_MESSAGE);
                setVisible(false);
                control.salir();
            }
            case PARTIDA_INICIADA -> {
                if (isShowing()) {
                    dispose();
                    alIniciar.run();
                }
            }
            case PARTIDA_TERMINADA -> {
                if (isShowing()) {
                    JOptionPane.showMessageDialog(this, modelo.getMensajeAdvertencia(),
                            Styles.TITULO_VENTANA, JOptionPane.INFORMATION_MESSAGE);
                    setVisible(false);
                    control.salir();
                }
            }
            default -> { }
        }
    }

    private void pintarSala(List<JugadorDTO> jugadores) {
        if (jugadores.isEmpty()) {
            return;
        }
        lista.clear();
        jugadores.forEach(lista::addElement);
        int n = jugadores.size();
        if (esAnfitrion) {
            btnIniciar.setEnabled(n >= MINIMO_JUGADORES);
            lblEstado.setText(n < MINIMO_JUGADORES ? "Esperando a otro jugador..." : "Ya puedes iniciar la partida");
        } else {
            lblEstado.setText("Esperando al anfitrión...");
        }
    }

    private class RenderJugador extends JLabel implements ListCellRenderer<JugadorDTO> {

        RenderJugador() {
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            setFont(Styles.FUENTE_DLG_NEGRITA);
            setIconTextGap(10);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends JugadorDTO> l, JugadorDTO j,
                                                      int indice, boolean sel, boolean foco) {
            setText(j.getNombre().equals(nombreJugador) ? j.getNombre() + "  (tú)" : j.getNombre());
            setIcon(new Circulo(j.getColor()));
            setBackground(indice % 2 == 0 ? Color.WHITE : Styles.COLOR_FONDO_TABLERO);
            return this;
        }
    }

    private record Circulo(Color color) implements Icon {

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillOval(x, y, getIconWidth(), getIconHeight());
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }
    }
}
