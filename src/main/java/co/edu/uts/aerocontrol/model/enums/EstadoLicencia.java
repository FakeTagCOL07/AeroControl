package co.edu.uts.aerocontrol.model.enums;

/** Estado de vigencia de una licencia (se calcula, no se guarda en BD). */
public enum EstadoLicencia {
    VIGENTE("Vigente", "text-bg-success"),
    POR_VENCER("Por vencer", "text-bg-warning"),
    VENCIDA("Vencida", "text-bg-danger"),
    SIN_VALIDAR("Sin validar", "text-bg-secondary"),
    SIN_REGISTRO("Sin registro", "text-bg-dark");

    private final String etiqueta;
    private final String clase;

    EstadoLicencia(String etiqueta, String clase) {
        this.etiqueta = etiqueta;
        this.clase = clase;
    }

    public String getEtiqueta() { return etiqueta; }

    /** Clase Bootstrap del badge. */
    public String getClase() { return clase; }
}
