package co.edu.uts.aerocontrol.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.aerocontrol.dto.VueloForm;
import co.edu.uts.aerocontrol.dto.VueloVista;
import co.edu.uts.aerocontrol.exception.ReglaNegocioException;
import co.edu.uts.aerocontrol.model.Aeropuerto;
import co.edu.uts.aerocontrol.model.Vuelo;
import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.model.enums.EstadoVuelo;
import co.edu.uts.aerocontrol.model.enums.Rol;
import co.edu.uts.aerocontrol.repository.AeropuertoRepository;
import co.edu.uts.aerocontrol.repository.AsignacionTripulacionRepository;
import co.edu.uts.aerocontrol.repository.RequerimientoTripulacionRepository;
import co.edu.uts.aerocontrol.repository.UsuarioRepository;
import co.edu.uts.aerocontrol.repository.VueloRepository;
import co.edu.uts.aerocontrol.util.TiempoUtil;

// HU-03: CRUD de vuelos con horas UTC/local
@Service
public class VueloService {

    private final VueloRepository vuelos;
    private final AeropuertoRepository aeropuertos;
    private final UsuarioRepository usuarios;
    private final RequerimientoTripulacionRepository requerimientos;
    private final AsignacionTripulacionRepository asignaciones;
    private final AuditoriaService auditoria;
    private final TripulacionService tripulacion;
    private final ClimaService clima;
    private final NotificacionService notificaciones;

    public VueloService(VueloRepository vuelos, AeropuertoRepository aeropuertos, UsuarioRepository usuarios,
                        RequerimientoTripulacionRepository requerimientos,
                        AsignacionTripulacionRepository asignaciones, AuditoriaService auditoria,
                        TripulacionService tripulacion, ClimaService clima, NotificacionService notificaciones) {
        this.tripulacion = tripulacion;
        this.clima = clima;
        this.notificaciones = notificaciones;
        this.vuelos = vuelos;
        this.aeropuertos = aeropuertos;
        this.usuarios = usuarios;
        this.requerimientos = requerimientos;
        this.asignaciones = asignaciones;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<VueloVista> listar() {
        return vuelos.findAllByOrderBySalidaUtcDesc().stream().map(VueloVista::new).toList();
    }

    @Transactional(readOnly = true)
    public List<Aeropuerto> listarAeropuertos() {
        return aeropuertos.findAll().stream()
                .sorted((a, b) -> a.getCodigo().compareToIgnoreCase(b.getCodigo()))
                .toList();
    }

    @Transactional(readOnly = true)
    public VueloVista obtenerVista(Long id) {
        return new VueloVista(buscar(id));
    }

    /** Devuelve el formulario con las horas convertidas de UTC a la hora local de cada aeropuerto. */
    @Transactional(readOnly = true)
    public VueloForm formularioDe(Long id) {
        Vuelo v = buscar(id);
        verificarEditable(v);
        VueloForm f = new VueloForm();
        f.setCodigo(v.getCodigo());
        f.setOrigenId(v.getOrigen().getId());
        f.setDestinoId(v.getDestino().getId());
        f.setSalidaLocal(TiempoUtil.utcALocal(v.getSalidaUtc(), v.getOrigen().getZonaHoraria()));
        f.setLlegadaLocal(TiempoUtil.utcALocal(v.getLlegadaUtc(), v.getDestino().getZonaHoraria()));
        return f;
    }

    @Transactional
    public Vuelo crear(VueloForm form, Long actorId) {
        String codigo = normalizar(form.getCodigo());
        if (vuelos.existsByCodigoIgnoreCase(codigo)) {
            throw new ReglaNegocioException("codigo", "Ya existe un vuelo con ese código.");
        }
        Vuelo v = new Vuelo();
        v.setCodigo(codigo);
        v.setEstado(EstadoVuelo.PROGRAMADO);
        v.setCreadoPor(usuarios.getReferenceById(actorId));
        aplicar(v, form);
        v = vuelos.save(v);
        auditoria.registrar(actorId, "VUELO_CREADO", "Vuelo", detalle(v));
        return v;
    }

    @Transactional
    public Vuelo actualizar(Long id, VueloForm form, Long actorId) {
        Vuelo v = buscar(id);
        verificarEditable(v);
        String codigo = normalizar(form.getCodigo());
        if (vuelos.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw new ReglaNegocioException("codigo", "Ya existe otro vuelo con ese código.");
        }
        boolean tieneTripulacion = !asignaciones.findByVueloId(id).isEmpty();
        LocalDateTime salidaAnterior = v.getSalidaUtc();
        LocalDateTime llegadaAnterior = v.getLlegadaUtc();
        Long origenAnterior = v.getOrigen().getId();
        Long destinoAnterior = v.getDestino().getId();
        v.setCodigo(codigo);
        aplicar(v, form);
        boolean cambioItinerario = !salidaAnterior.equals(v.getSalidaUtc())
                || !llegadaAnterior.equals(v.getLlegadaUtc())
                || !origenAnterior.equals(v.getOrigen().getId())
                || !destinoAnterior.equals(v.getDestino().getId());
        if (tieneTripulacion && cambioItinerario) {
            throw new ReglaNegocioException("salidaLocal",
                    "El vuelo ya tiene tripulación asignada: no se pueden cambiar horarios ni ruta. "
                            + "Quita primero a los tripulantes (o solo edita el código).");
        }
        v = vuelos.save(v);
        auditoria.registrar(actorId, "VUELO_EDITADO", "Vuelo", detalle(v));
        return v;
    }

    @Transactional
    public void cancelar(Long id, Long actorId) {
        Vuelo v = buscar(id);
        if (v.getEstado() == EstadoVuelo.CANCELADO) {
            throw new ReglaNegocioException("El vuelo ya está cancelado.");
        }
        v.setEstado(EstadoVuelo.CANCELADO);
        vuelos.save(v);
        auditoria.registrar(actorId, "VUELO_CANCELADO", "Vuelo", detalle(v));
        notificaciones.notificarTripulacion(v, "Vuelo " + v.getCodigo() + " cancelado",
                "El vuelo " + v.getCodigo() + " (" + v.getOrigen().getCodigo() + " → " + v.getDestino().getCodigo()
                        + ") fue cancelado. Ya no hace parte de tu itinerario.", false);
    }

    /**
     * Siguiente paso tras completar la tripulacion: PROGRAMADO -> EN_VALIDACION.
     * Desde aqui el vuelo queda a cargo del despachador (clima y check-in operativo).
     */
    @Transactional
    public void enviarAValidacion(Long id, Long actorId) {
        Vuelo v = buscar(id);
        if (v.getEstado() != EstadoVuelo.PROGRAMADO) {
            throw new ReglaNegocioException("Solo se puede enviar a validación un vuelo PROGRAMADO (este está "
                    + v.getEstado().name().toLowerCase().replace('_', ' ') + ").");
        }
        List<String> faltan = tripulacion.faltantes(id);
        if (!faltan.isEmpty()) {
            throw new ReglaNegocioException("La tripulación no está completa. " + String.join(" ", faltan));
        }
        v.setEstado(EstadoVuelo.EN_VALIDACION);
        vuelos.save(v);
        auditoria.registrar(actorId, "VUELO_EN_VALIDACION", "Vuelo", detalle(v));
        clima.aplicarBloqueo(v, actorId); // si un intento previo dejo un reporte no apto, vuelve a bloquearse

        for (Usuario d : usuarios.findByRol(Rol.DESPACHADOR)) {
            if (d.isActivo()) {
                notificaciones.notificar(d.getId(), v, "Vuelo " + v.getCodigo() + " pendiente de validación",
                        "El vuelo " + v.getCodigo() + " (" + v.getOrigen().getCodigo() + " → "
                                + v.getDestino().getCodigo() + ") tiene la tripulación completa y espera el reporte "
                                + "de clima y tu check-in operativo.");
            }
        }
    }

    @Transactional
    public void eliminar(Long id, Long actorId) {
        Vuelo v = buscar(id);
        if (!requerimientos.findByVueloId(id).isEmpty() || !asignaciones.findByVueloId(id).isEmpty()) {
            throw new ReglaNegocioException(
                    "No se puede eliminar: el vuelo tiene requerimientos o tripulación asignada. Cancélalo en su lugar.");
        }
        String detalle = detalle(v);
        try {
            vuelos.delete(v);
            vuelos.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ReglaNegocioException(
                    "No se puede eliminar: el vuelo tiene registros asociados (clima, check-in, etc.). Cancélalo en su lugar.");
        }
        auditoria.registrar(actorId, "VUELO_ELIMINADO", "Vuelo", detalle);
    }

    // ---------- internos ----------

    private Vuelo buscar(Long id) {
        return vuelos.findById(id).orElseThrow(() -> new ReglaNegocioException("El vuelo no existe."));
    }

    private void verificarEditable(Vuelo v) {
        if (v.getEstado() == EstadoVuelo.APROBADO || v.getEstado() == EstadoVuelo.CANCELADO) {
            throw new ReglaNegocioException("Un vuelo " + v.getEstado().name().toLowerCase()
                    + " no se puede editar.");
        }
    }

    /** Valida origen/destino y fechas, y convierte de hora local a UTC. */
    private void aplicar(Vuelo v, VueloForm form) {
        if (form.getOrigenId().equals(form.getDestinoId())) {
            throw new ReglaNegocioException("destinoId", "El destino debe ser distinto del origen.");
        }
        Aeropuerto origen = aeropuertos.findById(form.getOrigenId())
                .orElseThrow(() -> new ReglaNegocioException("origenId", "El aeropuerto de origen no existe."));
        Aeropuerto destino = aeropuertos.findById(form.getDestinoId())
                .orElseThrow(() -> new ReglaNegocioException("destinoId", "El aeropuerto de destino no existe."));

        LocalDateTime salidaUtc = TiempoUtil.localAUtc(form.getSalidaLocal(), origen.getZonaHoraria());
        LocalDateTime llegadaUtc = TiempoUtil.localAUtc(form.getLlegadaLocal(), destino.getZonaHoraria());
        if (!llegadaUtc.isAfter(salidaUtc)) {
            throw new ReglaNegocioException("llegadaLocal",
                    "La llegada debe ser posterior a la salida (se comparan en UTC).");
        }
        v.setOrigen(origen);
        v.setDestino(destino);
        v.setSalidaUtc(salidaUtc);
        v.setLlegadaUtc(llegadaUtc);
    }

    private String normalizar(String codigo) {
        return codigo.trim().toUpperCase();
    }

    private String detalle(Vuelo v) {
        return v.getCodigo() + " " + v.getOrigen().getCodigo() + "->" + v.getDestino().getCodigo()
                + " salida UTC " + v.getSalidaUtc() + " (" + v.getEstado() + ")";
    }
}