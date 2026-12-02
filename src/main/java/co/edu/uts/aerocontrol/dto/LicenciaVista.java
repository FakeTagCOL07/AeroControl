package co.edu.uts.aerocontrol.dto;

import co.edu.uts.aerocontrol.model.Licencia;
import co.edu.uts.aerocontrol.model.enums.EstadoLicencia;

/** Licencia con su estado de vigencia calculado. */
public class LicenciaVista {

    private final Licencia licencia;
    private final EstadoLicencia estado;

    public LicenciaVista(Licencia licencia, EstadoLicencia estado) {
        this.licencia = licencia;
        this.estado = estado;
    }

    public Licencia getLicencia() { return licencia; }
    public EstadoLicencia getEstado() { return estado; }
}
