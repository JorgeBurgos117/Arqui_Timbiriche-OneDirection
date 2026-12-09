package red;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

// Cada mensaje viaja como [4 bytes de longitud][bytes del mensaje] (adaptado de Calvert y Donahoo).
public class LengthFramer {

    public static final int LONGITUD_MAXIMA = 1024 * 1024;

    private final DataInputStream entrada;

    public LengthFramer(InputStream entrada) {
        this.entrada = entrada == null ? null : new DataInputStream(entrada);
    }

    public void frameMsg(byte[] mensaje, OutputStream salida) throws IOException {
        if (mensaje.length > LONGITUD_MAXIMA) {
            throw new IOException("Mensaje demasiado grande: " + mensaje.length + " bytes");
        }
        DataOutputStream out = new DataOutputStream(salida);
        out.writeInt(mensaje.length);
        out.write(mensaje);
        out.flush();
    }

    // null si el otro lado cerró sin mandar más
    public byte[] nextMsg() throws IOException {
        if (entrada == null) {
            throw new IllegalStateException("Este framer no tiene flujo de entrada");
        }
        int longitud;
        try {
            longitud = entrada.readInt();
        } catch (EOFException e) {
            return null;
        }
        if (longitud < 0 || longitud > LONGITUD_MAXIMA) {
            throw new IOException("Longitud de mensaje inválida: " + longitud);
        }
        byte[] mensaje = new byte[longitud];
        entrada.readFully(mensaje);
        return mensaje;
    }
}
