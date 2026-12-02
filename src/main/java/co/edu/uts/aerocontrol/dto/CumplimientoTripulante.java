package co.edu.uts.aerocontrol.dto;

import java.util.List;

import co.edu.uts.aerocontrol.model.AsignacionTripulacion;

/** Resultado de revisar licencias y horas de un tripulante asignado a un vuelo. Sin motivos = cumple. */
public class CumplimientoTripulante {

    private final AsignacionTripulacion asignacion;
    private final List<String> motivos;

    public CumplimientoTripulante(AsignacionTripulacion asignacion, List<String> motivos) {
        this.asignacion = asignacion;
        this.motivos = motivos;
    }

    public AsignacionTripulacion getAsignacion() { return asignacion; }
    public List<String> getMotivos() { return motivos; }
    public boolean isCumple() { return motivos.isEmpty(); }
}
