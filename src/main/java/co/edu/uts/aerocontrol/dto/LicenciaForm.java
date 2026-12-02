package co.edu.uts.aerocontrol.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import co.edu.uts.aerocontrol.model.enums.TipoLicencia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** HU-05: registro de una licencia de un tripulante. */
public class LicenciaForm {

    @NotNull(message = "Selecciona el tipo de licencia.")
    private TipoLicencia tipo;

    @NotBlank(message = "Ingresa el número de la licencia.")
    @Size(max = 40, message = "El número admite máximo 40 caracteres.")
    private String numero;

    @NotNull(message = "Ingresa la fecha de emisión.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaEmision;

    @NotNull(message = "Ingresa la fecha de vencimiento.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaVencimiento;

    public TipoLicencia getTipo() { return tipo; }
    public void setTipo(TipoLicencia tipo) { this.tipo = tipo; }

    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }

    public LocalDate getFechaEmision() { return fechaEmision; }
    public void setFechaEmision(LocalDate fechaEmision) { this.fechaEmision = fechaEmision; }

    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }
}
