package blackboard;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Guarda la última Entrada publicada ("get last"). También conserva las más recientes por id,
 * así una fuente que recibió el aviso de una entrada la recupera aunque ya se haya publicado otra.
 */
public class Pizarron {

    private static final int MAXIMO_RECIENTES = 256;

    private Entrada ultima;
    private final Map<Long, Entrada> recientes = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Entrada> mayor) {
            return size() > MAXIMO_RECIENTES;
        }
    };

    public synchronized void setUltima(Entrada entrada) {
        this.ultima = entrada;
        recientes.put(entrada.getId(), entrada);
    }

    public synchronized Entrada getUltima() {
        return ultima;
    }

    public synchronized Entrada buscar(long id) {
        Entrada e = recientes.get(id);
        return e != null ? e : ultima;
    }
}
