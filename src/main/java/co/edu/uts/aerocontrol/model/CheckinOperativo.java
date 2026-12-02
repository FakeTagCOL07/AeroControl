package co.edu.uts.aerocontrol.model;

import java.time.*;
import jakarta.persistence.*;
import co.edu.uts.aerocontrol.model.enums.*;

@Entity
@Table(name = "checkins_operativos")
public class CheckinOperativo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "vuelo_id", nullable = false, unique = true)
    private Vuelo vuelo;

    @ManyToOne
    @JoinColumn(name = "despachador_id", nullable = false)
    private Usuario despachador;

    @Column(nullable = false)
    private boolean aprobado;

    @Column(length = 500)
    private String observaciones;

    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    public CheckinOperativo() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Vuelo getVuelo() {
        return vuelo;
    }

    public void setVuelo(Vuelo vuelo) {
        this.vuelo = vuelo;
    }

    public Usuario getDespachador() {
        return despachador;
    }

    public void setDespachador(Usuario despachador) {
        this.despachador = despachador;
    }

    public boolean isAprobado() {
        return aprobado;
    }

    public void setAprobado(boolean aprobado) {
        this.aprobado = aprobado;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }
}
