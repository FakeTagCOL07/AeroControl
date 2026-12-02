package co.edu.uts.aerocontrol.dto;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Formulario de vuelo. Las horas se capturan en hora LOCAL del aeropuerto (salida: origen, llegada: destino). */
public class VueloForm {

    @NotBlank(message = "Ingresa el código del vuelo.")
    @Size(min = 3, max = 15, message = "El código debe tener entre 3 y 15 caracteres.")
    @Pattern(regexp = "[A-Za-z0-9-]*", message = "Solo letras, números y guion.")
    private String codigo;

    @NotNull(message = "Selecciona el aeropuerto de origen.")
    private Long origenId;

    @NotNull(message = "Selecciona el aeropuerto de destino.")
    private Long destinoId;

    @NotNull(message = "Ingresa la fecha y hora de salida (local del origen).")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime salidaLocal;

    @NotNull(message = "Ingresa la fecha y hora de llegada (local del destino).")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime llegadaLocal;

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public Long getOrigenId() { return origenId; }
    public void setOrigenId(Long origenId) { this.origenId = origenId; }

    public Long getDestinoId() { return destinoId; }
    public void setDestinoId(Long destinoId) { this.destinoId = destinoId; }

    public LocalDateTime getSalidaLocal() { return salidaLocal; }
    public void setSalidaLocal(LocalDateTime salidaLocal) { this.salidaLocal = salidaLocal; }

    public LocalDateTime getLlegadaLocal() { return llegadaLocal; }
    public void setLlegadaLocal(LocalDateTime llegadaLocal) { this.llegadaLocal = llegadaLocal; }
}