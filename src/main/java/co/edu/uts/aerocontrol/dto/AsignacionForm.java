package co.edu.uts.aerocontrol.dto;

import co.edu.uts.aerocontrol.model.enums.Cargo;
import jakarta.validation.constraints.NotNull;

public class AsignacionForm {

    @NotNull(message = "Selecciona el tripulante.")
    private Long tripulanteId;

    @NotNull(message = "Selecciona el cargo.")
    private Cargo cargo;

    public Long getTripulanteId() { return tripulanteId; }
    public void setTripulanteId(Long tripulanteId) { this.tripulanteId = tripulanteId; }

    public Cargo getCargo() { return cargo; }
    public void setCargo(Cargo cargo) { this.cargo = cargo; }
}