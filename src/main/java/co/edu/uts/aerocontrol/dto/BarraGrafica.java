package co.edu.uts.aerocontrol.dto;

/** Dato de una gráfica del panel (anillo, barras o columnas). */
public class BarraGrafica {

    private final String etiqueta;
    private final long valor;
    private final int porcentaje;
    private final String color;

    public BarraGrafica(String etiqueta, long valor, int porcentaje, String color) {
        this.etiqueta = etiqueta;
        this.valor = valor;
        this.porcentaje = porcentaje;
        this.color = color;
    }

    public String getEtiqueta() { return etiqueta; }
    public long getValor() { return valor; }
    public int getPorcentaje() { return porcentaje; }

    /** Color en hexadecimal, por ejemplo #22c55e. */
    public String getColor() { return color; }
}
