package co.edu.uts.aerocontrol.dto;

import co.edu.uts.aerocontrol.model.enums.Cargo;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class RequerimientoForm {

    @NotNull(message = "Selecciona el cargo.")
    private Cargo cargo;

    @NotNull(message = "Ingresa la cantidad.")
    @Min(value = 1, message = "La cantidad debe ser al menos 1.")
    @Max(value = 20, message = "La cantidad máxima es 20.")
    private Integer cantidad;

    public Cargo getCargo() { return cargo; }
    public void setCargo(Cargo cargo) { this.cargo = cargo; }

    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
}