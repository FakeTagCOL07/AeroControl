package co.edu.uts.aerocontrol.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** HU-07: reporte meteorologico de un aeropuerto del vuelo. "Apto" lo calcula el sistema, no el usuario. */
public class ClimaForm {

    @NotNull(message = "Selecciona el aeropuerto.")
    private Long aeropuertoId;

    @NotBlank(message = "Ingresa la condición meteorológica.")
    @Size(max = 80, message = "La condición admite máximo 80 caracteres.")
    private String condicion;

    @NotNull(message = "Ingresa la visibilidad en km.")
    @DecimalMin(value = "0.0", message = "La visibilidad no puede ser negativa.")
    @DecimalMax(value = "100.0", message = "La visibilidad máxima es 100 km.")
    private Double visibilidadKm;

    @NotNull(message = "Ingresa la velocidad del viento en km/h.")
    @DecimalMin(value = "0.0", message = "El viento no puede ser negativo.")
    @DecimalMax(value = "400.0", message = "El viento máximo es 400 km/h.")
    private Double vientoKmh;

    @DecimalMin(value = "-60.0", message = "La temperatura mínima es -60 °C.")
    @DecimalMax(value = "60.0", message = "La temperatura máxima es 60 °C.")
    private Double temperaturaC;

    @Size(max = 500, message = "Las observaciones admiten máximo 500 caracteres.")
    private String observaciones;

    public Long getAeropuertoId() { return aeropuertoId; }
    public void setAeropuertoId(Long aeropuertoId) { this.aeropuertoId = aeropuertoId; }

    public String getCondicion() { return condicion; }
    public void setCondicion(String condicion) { this.condicion = condicion; }

    public Double getVisibilidadKm() { return visibilidadKm; }
    public void setVisibilidadKm(Double visibilidadKm) { this.visibilidadKm = visibilidadKm; }

    public Double getVientoKmh() { return vientoKmh; }
    public void setVientoKmh(Double vientoKmh) { this.vientoKmh = vientoKmh; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

    public Double getTemperaturaC() { return temperaturaC; }
    public void setTemperaturaC(Double temperaturaC) { this.temperaturaC = temperaturaC; }
}
