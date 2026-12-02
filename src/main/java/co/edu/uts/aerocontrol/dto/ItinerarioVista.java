package co.edu.uts.aerocontrol.dto;

import co.edu.uts.aerocontrol.model.AsignacionTripulacion;
import co.edu.uts.aerocontrol.model.enums.Cargo;

/** HU-10: un vuelo del itinerario personal del tripulante, con su cargo. */
public class ItinerarioVista {

    private final VueloVista vuelo;
    private final Cargo cargo;

    public ItinerarioVista(AsignacionTripulacion a) {
        this.vuelo = new VueloVista(a.getVuelo());
        this.cargo = a.getCargo();
    }

    public VueloVista getVuelo() { return vuelo; }
    public Cargo getCargo() { return cargo; }
}
