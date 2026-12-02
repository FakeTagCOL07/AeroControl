package co.edu.uts.aerocontrol.model;

import java.time.*;
import jakarta.persistence.*;
import co.edu.uts.aerocontrol.model.enums.*;

@Entity
@Table(name = "licencias")
public class Licencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "tripulante_id", nullable = false)
    private Usuario tripulante;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoLicencia tipo;

    @Column(nullable = false, length = 40)
    private String numero;

    @Column(nullable = false)
    private LocalDate fechaEmision;

    @Column(nullable = false)
    private LocalDate fechaVencimiento;

    @Column(nullable = false)
    private boolean validada = false;

    @ManyToOne
    @JoinColumn(name = "validada_por_id", nullable = true)
    private Usuario validadaPor;

    public Licencia() {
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

    public TipoLicencia getTipo() {
        return tipo;
    }

    public void setTipo(TipoLicencia tipo) {
        this.tipo = tipo;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public LocalDate getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDate fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public boolean isValidada() {
        return validada;
    }

    public void setValidada(boolean validada) {
        this.validada = validada;
    }

    public Usuario getValidadaPor() {
        return validadaPor;
    }

    public void setValidadaPor(Usuario validadaPor) {
        this.validadaPor = validadaPor;
    }
}
