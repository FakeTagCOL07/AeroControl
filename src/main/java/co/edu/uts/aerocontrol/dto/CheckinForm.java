package co.edu.uts.aerocontrol.dto;

import jakarta.validation.constraints.Size;

/** HU-08: observaciones del check-in operativo (obligatorias solo al rechazar). */
public class CheckinForm {

    @Size(max = 500, message = "Las observaciones admiten máximo 500 caracteres.")
    private String observaciones;

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
}
