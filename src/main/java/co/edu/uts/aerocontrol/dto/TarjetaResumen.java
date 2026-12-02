package co.edu.uts.aerocontrol.dto;

/** Indicador del panel principal. */
public class TarjetaResumen {

    private final String etiqueta;
    private final String valor;
    private final String icono;
    private final String color;

    public TarjetaResumen(String etiqueta, String valor, String icono, String color) {
        this.etiqueta = etiqueta;
        this.valor = valor;
        this.icono = icono;
        this.color = color;
    }

    public String getEtiqueta() { return etiqueta; }
    public String getValor() { return valor; }
    public String getIcono() { return icono; }

    /** Nombre de color Bootstrap: primary, success, warning, danger, secondary. */
    public String getColor() { return color; }
}
