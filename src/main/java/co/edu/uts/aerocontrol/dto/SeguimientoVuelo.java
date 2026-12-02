package co.edu.uts.aerocontrol.dto;

import java.time.LocalDateTime;

import co.edu.uts.aerocontrol.model.enums.EstadoVuelo;

/** Estado de ejecucion de un vuelo: fase, ubicacion aproximada y avance en la ruta. */
public class SeguimientoVuelo {

    private final Long id;
    private final String codigo;
    private final String origenCodigo;
    private final String origenCiudad;
    private final String destinoCodigo;
    private final String destinoCiudad;
    private final LocalDateTime salidaUtc;
    private final LocalDateTime llegadaUtc;
    private final LocalDateTime salidaLocal;
    private final LocalDateTime llegadaLocal;
    private final String offsetOrigen;
    private final String offsetDestino;
    private final EstadoVuelo estado;
    private final String fase;
    private final String ubicacion;
    private final String etaTexto;
    private final String color;
    private final int progreso;
    private final int etapa;
    private final int orden;

    public SeguimientoVuelo(Long id, String codigo, String origenCodigo, String origenCiudad, String destinoCodigo,
                            String destinoCiudad, LocalDateTime salidaUtc, LocalDateTime llegadaUtc,
                            LocalDateTime salidaLocal, LocalDateTime llegadaLocal, String offsetOrigen,
                            String offsetDestino, EstadoVuelo estado, String fase, String ubicacion, String etaTexto,
                            String color, int progreso, int etapa, int orden) {
        this.id = id;
        this.codigo = codigo;
        this.origenCodigo = origenCodigo;
        this.origenCiudad = origenCiudad;
        this.destinoCodigo = destinoCodigo;
        this.destinoCiudad = destinoCiudad;
        this.salidaUtc = salidaUtc;
        this.llegadaUtc = llegadaUtc;
        this.salidaLocal = salidaLocal;
        this.llegadaLocal = llegadaLocal;
        this.offsetOrigen = offsetOrigen;
        this.offsetDestino = offsetDestino;
        this.estado = estado;
        this.fase = fase;
        this.ubicacion = ubicacion;
        this.etaTexto = etaTexto;
        this.color = color;
        this.progreso = progreso;
        this.etapa = etapa;
        this.orden = orden;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getOrigenCodigo() { return origenCodigo; }
    public String getOrigenCiudad() { return origenCiudad; }
    public String getDestinoCodigo() { return destinoCodigo; }
    public String getDestinoCiudad() { return destinoCiudad; }
    public LocalDateTime getSalidaUtc() { return salidaUtc; }
    public LocalDateTime getLlegadaUtc() { return llegadaUtc; }
    public LocalDateTime getSalidaLocal() { return salidaLocal; }
    public LocalDateTime getLlegadaLocal() { return llegadaLocal; }
    public String getOffsetOrigen() { return offsetOrigen; }
    public String getOffsetDestino() { return offsetDestino; }
    public EstadoVuelo getEstado() { return estado; }
    public String getFase() { return fase; }
    public String getUbicacion() { return ubicacion; }
    public String getEtaTexto() { return etaTexto; }

    /** Nombre de color Bootstrap: primary, success, warning, danger, secondary. */
    public String getColor() { return color; }

    /** Avance de la ruta, de 0 a 100. */
    public int getProgreso() { return progreso; }

    /** 0 cancelado, 1 programado, 2 validacion, 3 aprobado, 4 en vuelo, 5 aterrizado. */
    public int getEtapa() { return etapa; }
    public int getOrden() { return orden; }

    public boolean isEnVuelo() { return etapa == 4; }
    public boolean isFinalizado() { return etapa == 5; }
    public boolean isCancelado() { return etapa == 0; }
    public boolean isRetenido() { return estado == EstadoVuelo.BLOQUEADO_CLIMA; }
}
