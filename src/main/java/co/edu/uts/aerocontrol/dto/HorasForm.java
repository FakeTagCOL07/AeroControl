package co.edu.uts.aerocontrol.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/** HU-06: registro de horas de vuelo acumuladas de un tripulante. */
public class HorasForm {

    @NotNull(message = "Ingresa la fecha.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @NotNull(message = "Ingresa las horas de vuelo.")
    @DecimalMin(value = "0.1", message = "Las horas deben ser mayores que 0.")
    @DecimalMax(value = "24.0", message = "Un registro no puede superar 24 horas.")
    private Double horas;

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public Double getHoras() { return horas; }
    public void setHoras(Double horas) { this.horas = horas; }
}
