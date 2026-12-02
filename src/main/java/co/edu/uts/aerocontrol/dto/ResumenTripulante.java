package co.edu.uts.aerocontrol.dto;

import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.model.enums.EstadoLicencia;

/** Fila del panel del Gestor de Licencias: licencias y horas acumuladas de un tripulante. */
public class ResumenTripulante {

    private final Usuario tripulante;
    private final EstadoLicencia medica;
    private final EstadoLicencia tecnica;
    private final double horas28;
    private final double horas365;
    private final double limite28;
    private final double limite365;

    public ResumenTripulante(Usuario tripulante, EstadoLicencia medica, EstadoLicencia tecnica,
                             double horas28, double horas365, double limite28, double limite365) {
        this.tripulante = tripulante;
        this.medica = medica;
        this.tecnica = tecnica;
        this.horas28 = horas28;
        this.horas365 = horas365;
        this.limite28 = limite28;
        this.limite365 = limite365;
    }

    public Usuario getTripulante() { return tripulante; }
    public EstadoLicencia getMedica() { return medica; }
    public EstadoLicencia getTecnica() { return tecnica; }
    public double getHoras28() { return horas28; }
    public double getHoras365() { return horas365; }
    public double getLimite28() { return limite28; }
    public double getLimite365() { return limite365; }

    public int getPorcentaje28() { return porcentaje(horas28, limite28); }
    public int getPorcentaje365() { return porcentaje(horas365, limite365); }
    public boolean isExcede28() { return horas28 > limite28; }
    public boolean isExcede365() { return horas365 > limite365; }

    public boolean isLicenciasOk() {
        return esOk(medica) && esOk(tecnica);
    }

    /** Apto operativo: licencias vigentes y horas dentro de los limites. */
    public boolean isApto() {
        return isLicenciasOk() && !isExcede28() && !isExcede365();
    }

    private static boolean esOk(EstadoLicencia e) {
        return e == EstadoLicencia.VIGENTE || e == EstadoLicencia.POR_VENCER;
    }

    private static int porcentaje(double valor, double limite) {
        if (limite <= 0) return 0;
        return (int) Math.min(100, Math.round(valor * 100.0 / limite));
    }
}
