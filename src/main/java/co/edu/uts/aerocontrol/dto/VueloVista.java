package co.edu.uts.aerocontrol.dto;

import java.time.LocalDateTime;

import co.edu.uts.aerocontrol.model.Vuelo;
import co.edu.uts.aerocontrol.model.enums.EstadoVuelo;
import co.edu.uts.aerocontrol.util.TiempoUtil;

/** Vuelo listo para mostrar: hora UTC y hora local de cada aeropuerto. */
public class VueloVista {

    private final Vuelo vuelo;
    private final LocalDateTime salidaLocal;
    private final LocalDateTime llegadaLocal;
    private final String offsetOrigen;
    private final String offsetDestino;

    public VueloVista(Vuelo v) {
        this.vuelo = v;
        String zo = v.getOrigen().getZonaHoraria();
        String zd = v.getDestino().getZonaHoraria();
        this.salidaLocal = TiempoUtil.utcALocal(v.getSalidaUtc(), zo);
        this.llegadaLocal = TiempoUtil.utcALocal(v.getLlegadaUtc(), zd);
        this.offsetOrigen = TiempoUtil.etiquetaOffset(v.getSalidaUtc(), zo);
        this.offsetDestino = TiempoUtil.etiquetaOffset(v.getLlegadaUtc(), zd);
    }

    public Vuelo getVuelo() { return vuelo; }
    public Long getId() { return vuelo.getId(); }
    public String getCodigo() { return vuelo.getCodigo(); }
    public EstadoVuelo getEstado() { return vuelo.getEstado(); }
    public LocalDateTime getSalidaUtc() { return vuelo.getSalidaUtc(); }
    public LocalDateTime getLlegadaUtc() { return vuelo.getLlegadaUtc(); }
    public LocalDateTime getSalidaLocal() { return salidaLocal; }
    public LocalDateTime getLlegadaLocal() { return llegadaLocal; }
    public String getOffsetOrigen() { return offsetOrigen; }
    public String getOffsetDestino() { return offsetDestino; }

    /** Solo se puede editar mientras no esté aprobado ni cancelado. */
    public boolean isEditable() {
        return vuelo.getEstado() != EstadoVuelo.APROBADO && vuelo.getEstado() != EstadoVuelo.CANCELADO;
    }

    public boolean isCancelable() {
        return vuelo.getEstado() != EstadoVuelo.CANCELADO;
    }
}