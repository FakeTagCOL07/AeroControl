package co.edu.uts.aerocontrol.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Última condición meteorológica conocida de un aeropuerto (centro meteorológico). */
public class ClimaAeropuerto {

    private final String codigo;
    private final String ciudad;
    private final String nombre;
    private final boolean hayDatos;
    private final Double temperatura;
    private final double viento;
    private final double visibilidad;
    private final String condicion;
    private final boolean apto;
    private final LocalDateTime fecha;
    private final String icono;
    private final List<String> motivos;

    public ClimaAeropuerto(String codigo, String ciudad, String nombre, boolean hayDatos, Double temperatura,
                           double viento, double visibilidad, String condicion, boolean apto,
                           LocalDateTime fecha, String icono, List<String> motivos) {
        this.codigo = codigo;
        this.ciudad = ciudad;
        this.nombre = nombre;
        this.hayDatos = hayDatos;
        this.temperatura = temperatura;
        this.viento = viento;
        this.visibilidad = visibilidad;
        this.condicion = condicion;
        this.apto = apto;
        this.fecha = fecha;
        this.icono = icono;
        this.motivos = motivos;
    }

    public String getCodigo() { return codigo; }
    public String getCiudad() { return ciudad; }
    public String getNombre() { return nombre; }
    public boolean isHayDatos() { return hayDatos; }
    public Double getTemperatura() { return temperatura; }
    public double getViento() { return viento; }
    public double getVisibilidad() { return visibilidad; }
    public String getCondicion() { return condicion; }
    public boolean isApto() { return apto; }
    public LocalDateTime getFecha() { return fecha; }
    public String getIcono() { return icono; }
    public List<String> getMotivos() { return motivos; }
}
