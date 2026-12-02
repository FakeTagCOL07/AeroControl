package co.edu.uts.aerocontrol.model;

import java.time.*;
import jakarta.persistence.*;
import co.edu.uts.aerocontrol.model.enums.*;

@Entity
@Table(name = "vuelos")
public class Vuelo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 15)
    private String codigo;

    @ManyToOne
    @JoinColumn(name = "origen_id", nullable = false)
    private Aeropuerto origen;

    @ManyToOne
    @JoinColumn(name = "destino_id", nullable = false)
    private Aeropuerto destino;

    @Column(nullable = false)
    private LocalDateTime salidaUtc;

    @Column(nullable = false)
    private LocalDateTime llegadaUtc;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoVuelo estado = EstadoVuelo.PROGRAMADO;

    @ManyToOne
    @JoinColumn(name = "creado_por_id", nullable = false)
    private Usuario creadoPor;

    @Column(nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    public Vuelo() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public Aeropuerto getOrigen() {
        return origen;
    }

    public void setOrigen(Aeropuerto origen) {
        this.origen = origen;
    }

    public Aeropuerto getDestino() {
        return destino;
    }

    public void setDestino(Aeropuerto destino) {
        this.destino = destino;
    }

    public LocalDateTime getSalidaUtc() {
        return salidaUtc;
    }

    public void setSalidaUtc(LocalDateTime salidaUtc) {
        this.salidaUtc = salidaUtc;
    }

    public LocalDateTime getLlegadaUtc() {
        return llegadaUtc;
    }

    public void setLlegadaUtc(LocalDateTime llegadaUtc) {
        this.llegadaUtc = llegadaUtc;
    }

    public EstadoVuelo getEstado() {
        return estado;
    }

    public void setEstado(EstadoVuelo estado) {
        this.estado = estado;
    }

    public Usuario getCreadoPor() {
        return creadoPor;
    }

    public void setCreadoPor(Usuario creadoPor) {
        this.creadoPor = creadoPor;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
