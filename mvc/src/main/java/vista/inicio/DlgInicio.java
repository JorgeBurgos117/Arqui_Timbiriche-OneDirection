package vista.inicio;

import app.Configuracion;
import java.awt.CardLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import vista.util.Styles;

/** Pide el nombre y si se crea una partida (anfitrión) o se une a una existente. */
public class DlgInicio extends JDialog {

    public static final int PUERTO_POR_DEFECTO = 5000;

    private final JTextField txtNombre = new JTextField(16);
    private final JRadioButton rbCrear = new JRadioButton("Crear partida", true);
    private final JRadioButton rbUnirse = new JRadioButton("Unirme a una partida");
    private final JSpinner spPuntos = new JSpinner(new SpinnerNumberModel(10, 3, 20, 1));
    private final JSpinner spJugadores = new JSpinner(new SpinnerNumberModel(4, 2, 4, 1));
    private final JTextField txtPuertoCrear = new JTextField(String.valueOf(PUERTO_POR_DEFECTO), 6);
    private final JTextField txtIp = new JTextField("localhost", 14);
    private final JTextField txtPuertoUnirse = new JTextField(String.valueOf(PUERTO_POR_DEFECTO), 6);

    private Configuracion configuracion;

    public DlgInicio(List<String> ipsLocales) {
        super((java.awt.Frame) null, Styles.TITULO_VENTANA, true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel contenido = new JPanel(new GridBagLayout());
        contenido.setBackground(Styles.COLOR_FONDO);
        contenido.setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 4, 5, 4);
        c.anchor = GridBagConstraints.WEST;

        JLabel titulo = new JLabel(Styles.TITULO_VENTANA);
        titulo.setFont(Styles.FUENTE_TITULO_MENU);
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        contenido.add(titulo, c);

        c.gridwidth = 1;
        fila(contenido, c, 1, "Tu nombre:", txtNombre);

        ButtonGroup grupo = new ButtonGroup();
        grupo.add(rbCrear);
        grupo.add(rbUnirse);
        rbCrear.setOpaque(false);
        rbUnirse.setOpaque(false);
        JPanel modos = new JPanel();
        modos.setOpaque(false);
        modos.add(rbCrear);
        modos.add(rbUnirse);
        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 2;
        contenido.add(modos, c);

        JPanel crear = panel();
        GridBagConstraints cc = new GridBagConstraints();
        cc.insets = new Insets(4, 4, 4, 4);
        cc.anchor = GridBagConstraints.WEST;
        fila(crear, cc, 0, "Puntos por lado:", spPuntos);
        fila(crear, cc, 1, "Máximo de jugadores:", spJugadores);
        fila(crear, cc, 2, "Puerto:", txtPuertoCrear);
        JLabel nota = new JLabel("Los demás se unen con tu IP: "
                + (ipsLocales.isEmpty() ? "localhost" : String.join(" / ", ipsLocales)));
        nota.setFont(Styles.FUENTE_NOTA_MENU);
        nota.setForeground(Styles.COLOR_TEXTO_SECUNDARIO);
        cc.gridx = 0;
        cc.gridy = 3;
        cc.gridwidth = 2;
        crear.add(nota, cc);

        JPanel unirse = panel();
        GridBagConstraints cu = new GridBagConstraints();
        cu.insets = new Insets(4, 4, 4, 4);
        cu.anchor = GridBagConstraints.WEST;
        fila(unirse, cu, 0, "IP del anfitrión:", txtIp);
        fila(unirse, cu, 1, "Puerto:", txtPuertoUnirse);

        CardLayout tarjetas = new CardLayout();
        JPanel opciones = new JPanel(tarjetas);
        opciones.setOpaque(false);
        opciones.add(crear, "crear");
        opciones.add(unirse, "unirse");
        rbCrear.addActionListener(e -> tarjetas.show(opciones, "crear"));
        rbUnirse.addActionListener(e -> tarjetas.show(opciones, "unirse"));
        c.gridy = 3;
        contenido.add(opciones, c);

        JButton btnAceptar = new JButton("Continuar");
        btnAceptar.setFont(Styles.FUENTE_BOTON);
        btnAceptar.addActionListener(e -> aceptar());
        JButton btnSalir = new JButton("Salir");
        btnSalir.addActionListener(e -> dispose());
        JPanel botones = new JPanel();
        botones.setOpaque(false);
        botones.add(btnSalir);
        botones.add(btnAceptar);
        c.gridy = 4;
        c.anchor = GridBagConstraints.EAST;
        contenido.add(botones, c);

        getRootPane().setDefaultButton(btnAceptar);
        setContentPane(contenido);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    /** Muestra el diálogo y regresa lo elegido, o null si se canceló. */
    public Configuracion pedir() {
        setVisible(true);
        return configuracion;
    }

    private void aceptar() {
        String nombre = txtNombre.getText().trim();
        if (nombre.isEmpty() || nombre.length() > 12) {
            error("Escribe un nombre de 1 a 12 caracteres.");
            return;
        }
        boolean crear = rbCrear.isSelected();
        int puerto = puerto(crear ? txtPuertoCrear : txtPuertoUnirse);
        if (puerto < 0) {
            error("El puerto debe ser un número entre 1024 y 65535.");
            return;
        }
        String ip = txtIp.getText().trim();
        if (!crear && ip.isEmpty()) {
            error("Escribe la IP del anfitrión.");
            return;
        }
        configuracion = new Configuracion(nombre, crear, crear ? "127.0.0.1" : ip, puerto,
                (Integer) spPuntos.getValue(), (Integer) spJugadores.getValue());
        dispose();
    }

    private int puerto(JTextField campo) {
        try {
            int p = Integer.parseInt(campo.getText().trim());
            return p >= 1024 && p <= 65535 ? p : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void error(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, Styles.TITULO_VENTANA, JOptionPane.WARNING_MESSAGE);
    }

    private static JPanel panel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        return p;
    }

    private static void fila(JPanel panel, GridBagConstraints c, int y, String etiqueta, JComponent campo) {
        JLabel lbl = new JLabel(etiqueta);
        lbl.setFont(Styles.FUENTE_DLG);
        c.gridx = 0;
        c.gridy = y;
        c.gridwidth = 1;
        panel.add(lbl, c);
        c.gridx = 1;
        panel.add(campo, c);
    }
}
