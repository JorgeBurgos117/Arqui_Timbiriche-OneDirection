package app;

import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import vista.inicio.DlgInicio;
import vista.util.Styles;

public class Main {

    public static void main(String[] args) throws Exception {
        AtomicReference<Configuracion> elegida = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            UIManager.put("OptionPane.yesButtonText", "Sí");
            UIManager.put("OptionPane.noButtonText", "No");
            UIManager.put("OptionPane.cancelButtonText", "Cancelar");
            UIManager.put("OptionPane.okButtonText", "Aceptar");
            elegida.set(new DlgInicio(Ensamblador.ipsLocales()).pedir());
        });
        if (elegida.get() == null) {
            System.exit(0);
        }

        try {
            new Ensamblador().ensamblar(elegida.get());
        } catch (RuntimeException e) {
            e.printStackTrace();
            String mensaje = e.getMessage() != null ? e.getMessage() : e.toString();
            SwingUtilities.invokeAndWait(() -> JOptionPane.showMessageDialog(null, mensaje,
                    Styles.TITULO_VENTANA, JOptionPane.ERROR_MESSAGE));
            System.exit(1);
        }
    }
}
