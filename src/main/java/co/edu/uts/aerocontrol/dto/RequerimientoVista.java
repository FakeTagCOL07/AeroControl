package co.edu.uts.aerocontrol.dto;

import co.edu.uts.aerocontrol.model.RequerimientoTripulacion;
import co.edu.uts.aerocontrol.model.enums.Cargo;

/** Requerimiento con su avance de cobertura (cuantos tripulantes ya fueron asignados a ese cargo). */
public class RequerimientoVista {

    private final Long id;
    private final Cargo cargo;
    private final int cantidad;
    private final int asignados;

    public RequerimientoVista(RequerimientoTripulacion r, int asignados) {
        this.id = r.getId();
        this.cargo = r.getCargo();
        this.cantidad = r.getCantidad();
        this.asignados = asignados;
    }

    public Long getId() { return id; }
    public Cargo getCargo() { return cargo; }
    public int getCantidad() { return cantidad; }
    public int getAsignados() { return asignados; }
    public int getFaltan() { return Math.max(0, cantidad - asignados); }
    public boolean isCompleto() { return asignados >= cantidad; }
}