package co.edu.uts.aerocontrol.model.enums;

public enum Rol {
    ADMINISTRADOR("Administrador"),
    PLANIFICADOR_RUTAS("Planificador de Rutas"),
    GESTOR_LICENCIAS("Gestor de Licencias"),
    DESPACHADOR("Despachador de Vuelo"),
    PILOTO("Piloto / Tripulante");

    private final String etiqueta;

    Rol(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}