package presentacion.modelo;

import java.util.List;
import presentacion.dtos.FiguraDTO;
import presentacion.dtos.JugadorDTO;

public class FachadaModeloPresentacion implements IOperacionesModeloPresentacion, IConsultaModeloPresentacion {

    private final ControlModeloPresentacion control;
    private final ReceptorMovimientos receptor;

    public FachadaModeloPresentacion(ControlModeloPresentacion control, ReceptorMovimientos receptor) {
        this.control = control;
        this.receptor = receptor;
    }

    // Operaciones (vista -> modelo)
    @Override
    public void seleccionarPunto(int x, int y) {
        control.seleccionarPunto(x, y);
    }

    @Override
    public void solicitarInicio() {
        control.solicitarInicio();
    }

    @Override
    public void solicitarTerminar() {
        control.solicitarTerminar();
    }

    @Override
    public void abandonarPartida() {
        control.abandonarPartida();
    }

    // Consultas
    @Override
    public List<FiguraDTO> getFiguras() {
        return receptor.sacarFiguras();
    }

    @Override
    public List<JugadorDTO> getJugadores() {
        return receptor.sacarJugadores();
    }

    @Override
    public String getMensajeAdvertencia() {
        return receptor.getMensajeAdvertencia();
    }

    @Override
    public boolean esMiTurno() {
        return control.esMiTurno();
    }

    @Override
    public int getTamanoCelda() {
        return receptor.getTamanoCelda();
    }

    // Observadores (las vistas se suscriben aquí, no al receptor)
    @Override
    public void agregarObservador(IObservadorPresentacion o) {
        receptor.agregarObservador(o);
    }

    @Override
    public void eliminarObservador(IObservadorPresentacion o) {
        receptor.eliminarObservador(o);
    }
}