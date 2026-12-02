package co.edu.uts.aerocontrol.service;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.aerocontrol.dto.ItinerarioVista;
import co.edu.uts.aerocontrol.model.enums.EstadoVuelo;
import co.edu.uts.aerocontrol.repository.AsignacionTripulacionRepository;

/** HU-10: itinerario personal del piloto / tripulante. */
@Service
public class PilotoService {

    private static final Set<EstadoVuelo> PENDIENTES =
            Set.of(EstadoVuelo.PROGRAMADO, EstadoVuelo.EN_VALIDACION, EstadoVuelo.BLOQUEADO_CLIMA);

    private final AsignacionTripulacionRepository asignaciones;

    public PilotoService(AsignacionTripulacionRepository asignaciones) {
        this.asignaciones = asignaciones;
    }

    /** Vuelos con visto bueno operativo (APROBADO): el itinerario confirmado. */
    @Transactional(readOnly = true)
    public List<ItinerarioVista> confirmados(Long tripulanteId) {
        return filtrar(tripulanteId, Set.of(EstadoVuelo.APROBADO));
    }

    /** Vuelos asignados que todavia esperan aprobacion (o estan bloqueados por clima). */
    @Transactional(readOnly = true)
    public List<ItinerarioVista> pendientes(Long tripulanteId) {
        return filtrar(tripulanteId, PENDIENTES);
    }

    @Transactional(readOnly = true)
    public List<ItinerarioVista> cancelados(Long tripulanteId) {
        return filtrar(tripulanteId, Set.of(EstadoVuelo.CANCELADO));
    }

    private List<ItinerarioVista> filtrar(Long tripulanteId, Set<EstadoVuelo> estados) {
        return asignaciones.findByTripulanteId(tripulanteId).stream()
                .filter(a -> estados.contains(a.getVuelo().getEstado()))
                .sorted(Comparator.comparing(a -> a.getVuelo().getSalidaUtc()))
                .map(ItinerarioVista::new)
                .toList();
    }

    /** Cargo de la asignación más reciente del tripulante (o null si nunca fue asignado). */
    @Transactional(readOnly = true)
    public co.edu.uts.aerocontrol.model.enums.Cargo cargoDe(Long tripulanteId) {
        return asignaciones.findByTripulanteId(tripulanteId).stream()
                .max(Comparator.comparing(a -> a.getFechaAsignacion()))
                .map(a -> a.getCargo())
                .orElse(null);
    }

    /** Vuelos aprobados cuya llegada ya ocurrió (vuelos realizados). */
    @Transactional(readOnly = true)
    public List<ItinerarioVista> realizados(Long tripulanteId) {
        java.time.LocalDateTime ahora = java.time.LocalDateTime.now(java.time.ZoneOffset.UTC);
        return confirmados(tripulanteId).stream()
                .filter(i -> i.getVuelo().getLlegadaUtc().isBefore(ahora))
                .toList();
    }

    /** Vuelos aprobados que todavía no han llegado (próximos), del más cercano al más lejano. */
    @Transactional(readOnly = true)
    public List<ItinerarioVista> proximos(Long tripulanteId) {
        java.time.LocalDateTime ahora = java.time.LocalDateTime.now(java.time.ZoneOffset.UTC);
        return confirmados(tripulanteId).stream()
                .filter(i -> !i.getVuelo().getLlegadaUtc().isBefore(ahora))
                .toList();
    }
}
