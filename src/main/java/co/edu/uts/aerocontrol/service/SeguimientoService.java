package co.edu.uts.aerocontrol.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.aerocontrol.dto.SeguimientoVuelo;
import co.edu.uts.aerocontrol.model.Aeropuerto;
import co.edu.uts.aerocontrol.model.Vuelo;
import co.edu.uts.aerocontrol.repository.VueloRepository;
import co.edu.uts.aerocontrol.util.TiempoUtil;

/** Seguimiento de la ejecucion de los vuelos: fase y ubicacion calculadas con la hora UTC actual. */
@Service
public class SeguimientoService {

    private final VueloRepository vuelos;

    public SeguimientoService(VueloRepository vuelos) {
        this.vuelos = vuelos;
    }

    @Transactional(readOnly = true)
    public List<SeguimientoVuelo> listar() {
        LocalDateTime ahora = LocalDateTime.now(ZoneOffset.UTC);
        return vuelos.findAll().stream()
                .map(v -> construir(v, ahora))
                .sorted(Comparator.comparingInt(SeguimientoVuelo::getOrden)
                        .thenComparing(SeguimientoVuelo::getSalidaUtc))
                .toList();
    }

    private SeguimientoVuelo construir(Vuelo v, LocalDateTime ahora) {
        Aeropuerto o = v.getOrigen();
        Aeropuerto d = v.getDestino();
        LocalDateTime salida = v.getSalidaUtc();
        LocalDateTime llegada = v.getLlegadaUtc();

        String enOrigen = "En tierra · " + o.getCiudad() + " (" + o.getCodigo() + ")";
        String fase = "";
        String ubicacion = "";
        String eta = "";
        String color = "secondary";
        int progreso = 0;
        int etapa = 1;
        int orden = 1;

        switch (v.getEstado()) {
            case CANCELADO -> {
                fase = "Cancelado";
                ubicacion = "Operación cancelada";
                etapa = 0;
                orden = 2;
            }
            case BLOQUEADO_CLIMA -> {
                fase = "Retenido por clima";
                ubicacion = enOrigen;
                color = "danger";
                etapa = 2;
            }
            case PROGRAMADO -> {
                fase = "Programado";
                ubicacion = enOrigen;
                color = "primary";
                etapa = 1;
            }
            case EN_VALIDACION -> {
                fase = "En validación";
                ubicacion = enOrigen;
                color = "warning";
                etapa = 2;
            }
            case APROBADO -> {
                if (ahora.isBefore(salida)) {
                    fase = "Listo para despegar";
                    ubicacion = enOrigen;
                    color = "success";
                    etapa = 3;
                    eta = "Despega en " + formatear(Duration.between(ahora, salida).toMinutes());
                } else if (ahora.isBefore(llegada)) {
                    long total = Math.max(1, Duration.between(salida, llegada).toSeconds());
                    long hecho = Duration.between(salida, ahora).toSeconds();
                    progreso = (int) Math.min(100, hecho * 100 / total);
                    fase = "En vuelo";
                    ubicacion = "En ruta " + o.getCodigo() + " → " + d.getCodigo() + " · " + progreso + "%";
                    color = "primary";
                    etapa = 4;
                    orden = 0;
                    eta = "Llega en " + formatear(Duration.between(ahora, llegada).toMinutes());
                } else {
                    fase = "Aterrizado";
                    ubicacion = "Llegó a " + d.getCiudad() + " (" + d.getCodigo() + ")";
                    progreso = 100;
                    color = "success";
                    etapa = 5;
                    orden = 2;
                }
            }
        }

        return new SeguimientoVuelo(v.getId(), v.getCodigo(), o.getCodigo(), o.getCiudad(), d.getCodigo(),
                d.getCiudad(), salida, llegada,
                TiempoUtil.utcALocal(salida, o.getZonaHoraria()), TiempoUtil.utcALocal(llegada, d.getZonaHoraria()),
                TiempoUtil.etiquetaOffset(salida, o.getZonaHoraria()),
                TiempoUtil.etiquetaOffset(llegada, d.getZonaHoraria()),
                v.getEstado(), fase, ubicacion, eta, color, progreso, etapa, orden);
    }

    private String formatear(long minutos) {
        if (minutos >= 60) {
            return (minutos / 60) + " h " + (minutos % 60) + " min";
        }
        return Math.max(minutos, 0) + " min";
    }
}
