package co.edu.uts.aerocontrol.model;

import java.time.*;
import jakarta.persistence.*;
import co.edu.uts.aerocontrol.model.enums.*;

@Entity
@Table(name = "reportes_clima")
public class ReporteClima {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "aeropuerto_id", nullable = false)
    private Aeropuerto aeropuerto;

    @ManyToOne
    @JoinColumn(name = "vuelo_id", nullable = true)
    private Vuelo vuelo;

    @Column(nullable = false, length = 80)
    private String condicion;

    @Column(nullable = false)
    private double visibilidadKm;

    @Column(nullable = false)
    private double vientoKmh;

    /** Temperatura en grados Celsius (opcional). */
    private Double temperaturaC;

    @Column(nullable = false)
    private boolean apto;

    @Column(length = 500)
    private String observaciones;

    @ManyToOne
    @JoinColumn(name = "registrado_por_id", nullable = false)
    private Usuario registradoPor;

    @Column(nullable = false)
    private LocalDateTime fechaReporte = LocalDateTime.now();

    public ReporteClima() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Aeropuerto getAeropuerto() {
        return aeropuerto;
    }

    public void setAeropuerto(Aeropuerto aeropuerto) {
        this.aeropuerto = aeropuerto;
    }

    public Vuelo getVuelo() {
        return vuelo;
    }

    public void setVuelo(Vuelo vuelo) {
        this.vuelo = vuelo;
    }

    public String getCondicion() {
        return condicion;
    }

    public void setCondicion(String condicion) {
        this.condicion = condicion;
    }

    public double getVisibilidadKm() {
        return visibilidadKm;
    }

    public void setVisibilidadKm(double visibilidadKm) {
        this.visibilidadKm = visibilidadKm;
    }

    public double getVientoKmh() {
        return vientoKmh;
    }

    public void setVientoKmh(double vientoKmh) {
        this.vientoKmh = vientoKmh;
    }

    public boolean isApto() {
        return apto;
    }

    public void setApto(boolean apto) {
        this.apto = apto;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public Usuario getRegistradoPor() {
        return registradoPor;
    }

    public void setRegistradoPor(Usuario registradoPor) {
        this.registradoPor = registradoPor;
    }

    public LocalDateTime getFechaReporte() {
        return fechaReporte;
    }

    public void setFechaReporte(LocalDateTime fechaReporte) {
        this.fechaReporte = fechaReporte;
    }

    public Double getTemperaturaC() { return temperaturaC; }
    public void setTemperaturaC(Double temperaturaC) { this.temperaturaC = temperaturaC; }
}
