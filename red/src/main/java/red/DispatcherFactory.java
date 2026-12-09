package red;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import red.api.IDispatcher;
import red.api.IFactoryRed;
import red.api.IReceptorExterno;

// Único lugar que crea y conecta las clases concretas de la red.
public class DispatcherFactory implements IFactoryRed {

    private final List<Dispatcher> dispatchers = new ArrayList<>();
    private final List<ServidorTCP> servidores = new ArrayList<>();
    private final List<Receptor> receptores = new ArrayList<>();

    @Override
    public synchronized IDispatcher crearDispatcher() {
        Dispatcher dispatcher = new Dispatcher();
        dispatcher.setClienteTCP(new ClienteTCP());
        dispatcher.iniciar();
        dispatchers.add(dispatcher);
        return dispatcher;
    }

    @Override
    public synchronized int crearReceptor(int puerto, IReceptorExterno externo) {
        Receptor receptor = new Receptor();
        receptor.setReceptorExterno(externo);
        receptor.iniciar();

        ServidorTCP servidorTCP = new ServidorTCP();
        servidorTCP.setPuerto(puerto);
        servidorTCP.setReceptor(receptor);
        try {
            servidorTCP.iniciar();
        } catch (IOException e) {
            receptor.detener();
            throw new UncheckedIOException("No se pudo escuchar en el puerto " + puerto, e);
        }
        receptores.add(receptor);
        servidores.add(servidorTCP);
        return servidorTCP.getPuerto();
    }

    // Deja de escuchar, termina de mandar lo pendiente y entrega lo que ya había llegado
    @Override
    public synchronized void detener() {
        servidores.forEach(ServidorTCP::detener);
        dispatchers.forEach(Dispatcher::detener);
        receptores.forEach(Receptor::detener);
        servidores.clear();
        dispatchers.clear();
        receptores.clear();
    }
}
