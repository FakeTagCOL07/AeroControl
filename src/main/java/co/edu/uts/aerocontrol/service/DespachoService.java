package co.edu.uts.aerocontrol.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.aerocontrol.dto.CheckinForm;
import co.edu.uts.aerocontrol.dto.CumplimientoTripulante;
import co.edu.uts.aerocontrol.dto.RequerimientoVista;
import co.edu.uts.aerocontrol.dto.VueloVista;
import co.edu.uts.aerocontrol.exception.ReglaNegocioException;
import co.edu.uts.aerocontrol.model.AsignacionTripulacion;
import co.edu.uts.aerocontrol.model.CheckinOperativo;
import co.edu.uts.aerocontrol.model.ReporteClima;
import co.edu.uts.aerocontrol.model.Vuelo;
import co.edu.uts.aerocontrol.model.enums.EstadoVuelo;
import co.edu.uts.aerocontrol.repository.CheckinOperativoRepository;
import co.edu.uts.aerocontrol.repository.VueloRepository;
import co.edu.uts.aerocontrol.repository.UsuarioRepository;
import co.edu.uts.aerocontrol.util.TiempoUtil;

/**
 * HU-08: check-in operativo del despachador.
 * Aprobar exige: tripulacion completa, licencias vigentes y horas dentro del limite de cada tripulante,
 * y clima apto en origen y destino. Al aprobar el vuelo pasa a APROBADO y se notifica (panel + correo).
 */
@Service
public class DespachoService {

    private final VueloRepository vuelos;
    private final CheckinOperativoRepository checkins;
    private final UsuarioRepository usuarios;
    private final TripulacionService tripulacion;
    private final CumplimientoService cumplimiento;
    private final ClimaService clima;
    private final NotificacionService notificaciones;
    private final AuditoriaService auditoria;

    public DespachoService(VueloRepository vuelos, CheckinOperativoRepository checkins, UsuarioRepository usuarios,
                           TripulacionService tripulacion, CumplimientoService cumplimiento, ClimaService clima,
                           NotificacionService notificaciones, AuditoriaService auditoria) {
        this.vuelos = vuelos;
        this.checkins = checkins;
        this.usuarios = usuarios;
        this.tripulacion = tripulacion;
        this.cumplimiento = cumplimiento;
        this.clima = clima;
        this.notificaciones = notificaciones;
        this.auditoria = auditoria;
    }

    // ---------- consultas ----------

    /** Vuelos que le interesan al despachador: en validacion, bloqueados por clima y aprobados. */
    @Transactional(readOnly = true)
    public List<VueloVista> vuelosParaDespacho() {
        return vuelos.findByEstadoInOrderBySalidaUtcAsc(
                        List.of(EstadoVuelo.EN_VALIDACION, EstadoVuelo.BLOQUEADO_CLIMA, EstadoVuelo.APROBADO))
                .stream().map(VueloVista::new).toList();
    }

    @Transactional(readOnly = true)
    public VueloVista vista(Long vueloId) {
        return new VueloVista(buscar(vueloId));
    }

    @Transactional(readOnly = true)
    public Optional<CheckinOperativo> checkinDe(Long vueloId) {
        return checkins.findByVueloId(vueloId);
    }

    /** Revisa licencias y horas de cada tripulante asignado. */
    @Transactional(readOnly = true)
    public List<CumplimientoTripulante> cumplimientoTripulacion(Long vueloId) {
        Vuelo v = buscar(vueloId);
        List<CumplimientoTripulante> r = new ArrayList<>();
        for (AsignacionTripulacion a : tripulacion.asignaciones(vueloId)) {
            r.add(new CumplimientoTripulante(a, cumplimiento.motivosIncumplimiento(a.getTripulante(), v)));
        }
        return r;
    }

    /** Todo lo que impide aprobar el vuelo ahora mismo. Lista vacia = se puede aprobar. */
    @Transactional(readOnly = true)
    public List<String> requisitosPendientes(Long vueloId) {
        return requisitosPendientes(vueloId, tripulacion.requerimientos(vueloId),
                cumplimientoTripulacion(vueloId), clima.reportesDe(vueloId));
    }

    /** Version que reutiliza datos ya cargados por la pantalla (una sola ronda de consultas a la BD). */
    @Transactional(readOnly = true)
    public List<String> requisitosPendientes(Long vueloId, List<RequerimientoVista> requerimientos,
                                             List<CumplimientoTripulante> cumplimientos,
                                             List<ReporteClima> reportes) {
        Vuelo v = buscar(vueloId);
        List<String> pendientes = new ArrayList<>(tripulacion.faltantes(requerimientos));
        for (CumplimientoTripulante c : cumplimientos) {
            pendientes.addAll(c.getMotivos());
        }
        pendientes.addAll(clima.motivosClima(v, reportes));
        return pendientes;
    }

    // ---------- check-in ----------

    @Transactional
    public void aprobar(Long vueloId, CheckinForm form, Long actorId) {
        Vuelo v = buscar(vueloId);
        exigirEstado(v, "aprobar", EstadoVuelo.EN_VALIDACION);

        List<String> pendientes = requisitosPendientes(vueloId);
        if (!pendientes.isEmpty()) {
            throw new ReglaNegocioException("No se puede aprobar el vuelo. " + String.join(" ", pendientes));
        }

        guardarCheckin(v, true, form, actorId);
        v.setEstado(EstadoVuelo.APROBADO);
        vuelos.save(v);
        auditoria.registrar(actorId, "CHECKIN_APROBADO", "Vuelo", v.getCodigo() + " aprobado para operar.");

        notificaciones.notificarInvolucrados(v, "Vuelo " + v.getCodigo() + " aprobado",
                "El vuelo " + v.getCodigo() + " (" + v.getOrigen().getCodigo() + " → " + v.getDestino().getCodigo()
                        + ") recibió el visto bueno operativo. " + descripcionSalida(v));
    }

    @Transactional
    public void rechazar(Long vueloId, CheckinForm form, Long actorId) {
        Vuelo v = buscar(vueloId);
        exigirEstado(v, "rechazar", EstadoVuelo.EN_VALIDACION, EstadoVuelo.BLOQUEADO_CLIMA);
        String obs = form.getObservaciones() == null ? "" : form.getObservaciones().trim();
        if (obs.isEmpty()) {
            throw new ReglaNegocioException("Escribe el motivo del rechazo en las observaciones.");
        }

        guardarCheckin(v, false, form, actorId);
        v.setEstado(EstadoVuelo.PROGRAMADO);
        vuelos.save(v);
        auditoria.registrar(actorId, "CHECKIN_RECHAZADO", "Vuelo", v.getCodigo() + ": " + obs);

        notificaciones.notificar(v.getCreadoPor().getId(), v, "Check-in rechazado: vuelo " + v.getCodigo(),
                "El despachador rechazó el vuelo " + v.getCodigo() + ". Motivo: " + obs
                        + " Corrige y vuelve a enviarlo a validación.");
    }

    // ---------- internos ----------

    private Vuelo buscar(Long id) {
        return vuelos.findById(id).orElseThrow(() -> new ReglaNegocioException("El vuelo no existe."));
    }

    private void exigirEstado(Vuelo v, String accion, EstadoVuelo... permitidos) {
        for (EstadoVuelo e : permitidos) {
            if (v.getEstado() == e) {
                return;
            }
        }
        throw new ReglaNegocioException("No se puede " + accion + " un vuelo en estado "
                + v.getEstado().name().toLowerCase().replace('_', ' ') + ".");
    }

    /** Un solo check-in por vuelo (vuelo_id es unico): si ya existe se actualiza. */
    private void guardarCheckin(Vuelo v, boolean aprobado, CheckinForm form, Long actorId) {
        CheckinOperativo c = checkins.findByVueloId(v.getId()).orElseGet(CheckinOperativo::new);
        c.setVuelo(v);
        c.setDespachador(usuarios.getReferenceById(actorId));
        c.setAprobado(aprobado);
        String obs = form.getObservaciones();
        c.setObservaciones(obs == null || obs.isBlank() ? null : obs.trim());
        c.setFecha(java.time.LocalDateTime.now());
        checkins.save(c);
    }

    private String descripcionSalida(Vuelo v) {
        String zona = v.getOrigen().getZonaHoraria();
        return "Salida: " + v.getSalidaUtc().toString().replace('T', ' ') + " UTC / "
                + TiempoUtil.utcALocal(v.getSalidaUtc(), zona).toString().replace('T', ' ')
                + " hora local de " + v.getOrigen().getCiudad() + " (" + zona + ").";
    }
}
