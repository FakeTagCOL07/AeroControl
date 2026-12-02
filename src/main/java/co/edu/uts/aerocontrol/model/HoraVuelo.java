package co.edu.uts.aerocontrol.model;

import java.time.*;
import jakarta.persistence.*;
import co.edu.uts.aerocontrol.model.enums.*;

@Entity
@Table(name = "horas_vuelo")
public class HoraVuelo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "tripulante_id", nullable = false)
    private Usuario tripulante;

    @ManyToOne
    @JoinColumn(name = "vuelo_id", nullable = true)
    private Vuelo vuelo;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private double horas;

    public HoraVuelo() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Usuario getTripulante() {
        return tripulante;
    }

    public void setTripulante(Usuario tripulante) {
        this.tripulante = tripulante;
    }

    public Vuelo getVuelo() {
        return vuelo;
    }

    public void setVuelo(Vuelo vuelo) {
        this.vuelo = vuelo;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public double getHoras() {
        return horas;
    }

    public void setHoras(double horas) {
        this.horas = horas;
    }
}
