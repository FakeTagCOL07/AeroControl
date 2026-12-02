package co.edu.uts.aerocontrol.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.aerocontrol.dto.AsignacionForm;
import co.edu.uts.aerocontrol.dto.RequerimientoForm;
import co.edu.uts.aerocontrol.dto.RequerimientoVista;
import co.edu.uts.aerocontrol.exception.ReglaNegocioException;
import co.edu.uts.aerocontrol.model.AsignacionTripulacion;
import co.edu.uts.aerocontrol.model.RequerimientoTripulacion;
import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.model.Vuelo;
import co.edu.uts.aerocontrol.model.enums.EstadoVuelo;
import co.edu.uts.aerocontrol.model.enums.Rol;
import co.edu.uts.aerocontrol.repository.AsignacionTripulacionRepository;
import co.edu.uts.aerocontrol.repository.RequerimientoTripulacionRepository;
import co.edu.uts.aerocontrol.repository.UsuarioRepository;
import co.edu.uts.aerocontrol.repository.VueloRepository;
import co.edu.uts.aerocontrol.util.TiempoUtil;

// HU-04: requerimientos de tripulacion y asignacion de tripulantes
@Service
public class TripulacionService {

    private final VueloRepository vuelos;
    private final RequerimientoTripulacionRepository requerimientos;
    private final AsignacionTripulacionRepository asignaciones;
    private final UsuarioRepository usuarios;
    private final CumplimientoService cumplimiento;
    private final NotificacionService notificaciones;
    private final AuditoriaService auditoria;

    public TripulacionService(VueloRepository vuelos, RequerimientoTripulacionRepository requerimientos,
                              AsignacionTripulacionRepository asignaciones, UsuarioRepository usuarios,
                              CumplimientoService cumplimiento, NotificacionService notificaciones,
                              AuditoriaService auditoria) {
        this.vuelos = vuelos;
        this.requerimientos = requerimientos;
        this.asignaciones = asignaciones;
        this.usuarios = usuarios;
        this.cumplimiento = cumplimiento;
        this.notificaciones = notificaciones;
        this.auditoria = auditoria;
    }

    // ---------- consultas ----------

    @Transactional(readOnly = true)
    public List<RequerimientoVista> requerimientos(Long vueloId) {
        List<AsignacionTripulacion> asignadas = asignaciones.findByVueloId(vueloId);
        return requerimientos.findByVueloId(vueloId).stream()
                .sorted(Comparator.comparing(r -> r.getCargo().ordinal()))
                .map(r -> new RequerimientoVista(r,
                        (int) asignadas.stream().filter(a -> a.getCargo() == r.getCargo()).count()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AsignacionTripulacion> asignaciones(Long vueloId) {
        return asignaciones.findByVueloId(vueloId).stream()
                .sorted(Comparator.comparing((AsignacionTripulacion a) -> a.getCargo().ordinal())
                        .thenComparing(a -> a.getTripulante().getNombre()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Usuario> pilotosActivos() {
        return usuarios.findByRol(Rol.PILOTO).stream()
                .filter(Usuario::isActivo)
                .sorted(Comparator.comparing(Usuario::getNombre))
                .toList();
    }

    /** Lo que falta para que la tripulacion este completa. Lista vacia = completa. */
    @Transactional(readOnly = true)
    public List<String> faltantes(Long vueloId) {
        return faltantes(requerimientos(vueloId));
    }

    /** Igual que faltantes(vueloId) pero con los requerimientos ya cargados (evita repetir consultas). */
    public List<String> faltantes(List<RequerimientoVista> reqs) {
        List<String> faltan = new ArrayList<>();
        if (reqs.isEmpty()) {
            faltan.add("Define los requerimientos de tripulación.");
            return faltan;
        }
        for (RequerimientoVista r : reqs) {
            if (!r.isCompleto()) {
                faltan.add("Faltan " + r.getFaltan() + " para el cargo " + r.getCargo().name().replace('_', ' ') + ".");
            }
        }
        return faltan;
    }

    // ---------- requerimientos ----------

    @Transactional
    public void agregarRequerimiento(Long vueloId, RequerimientoForm form, Long actorId) {
        Vuelo v = vueloModificable(vueloId);
        boolean existe = requerimientos.findByVueloId(vueloId).stream()
                .anyMatch(r -> r.getCargo() == form.getCargo());
        if (existe) {
            throw new ReglaNegocioException("Ya existe un requerimiento para el cargo " + form.getCargo()
                    + ". Elimínalo y créalo de nuevo si quieres cambiar la cantidad.");
        }
        RequerimientoTripulacion r = new RequerimientoTripulacion();
        r.setVuelo(v);
        r.setCargo(form.getCargo());
        r.setCantidad(form.getCantidad());
        requerimientos.save(r);
        auditoria.registrar(actorId, "REQUERIMIENTO_CREADO", "Vuelo",
                v.getCodigo() + ": " + form.getCantidad() + " x " + form.getCargo());
        revertirSiIncompleto(v, actorId);
    }

    @Transactional
    public void eliminarRequerimiento(Long vueloId, Long requerimientoId, Long actorId) {
        Vuelo v = vueloModificable(vueloId);
        RequerimientoTripulacion r = requerimientos.findById(requerimientoId)
                .filter(x -> x.getVuelo().getId().equals(vueloId))
                .orElseThrow(() -> new ReglaNegocioException("El requerimiento no existe."));
        boolean hayAsignados = asignaciones.findByVueloId(vueloId).stream()
                .anyMatch(a -> a.getCargo() == r.getCargo());
        if (hayAsignados) {
            throw new ReglaNegocioException("No se puede eliminar: hay tripulantes asignados al cargo "
                    + r.getCargo() + ". Quítalos primero.");
        }
        requerimientos.delete(r);
        auditoria.registrar(actorId, "REQUERIMIENTO_ELIMINADO", "Vuelo", v.getCodigo() + ": " + r.getCargo());
        revertirSiIncompleto(v, actorId);
    }

    // ---------- asignaciones ----------

    @Transactional
    public void asignar(Long vueloId, AsignacionForm form, Long actorId) {
        Vuelo v = vueloModificable(vueloId);

        Usuario t = usuarios.findById(form.getTripulanteId())
                .orElseThrow(() -> new ReglaNegocioException("El tripulante no existe."));
        if (t.getRol() != Rol.PILOTO || !t.isActivo()) {
            throw new ReglaNegocioException("Solo se pueden asignar usuarios activos con rol Piloto / Tripulante.");
        }

        List<AsignacionTripulacion> delVuelo = asignaciones.findByVueloId(vueloId);
        if (delVuelo.stream().anyMatch(a -> a.getTripulante().getId().equals(t.getId()))) {
            throw new ReglaNegocioException(t.getNombre() + " ya está asignado a este vuelo.");
        }

        RequerimientoTripulacion req = requerimientos.findByVueloId(vueloId).stream()
                .filter(r -> r.getCargo() == form.getCargo())
                .findFirst()
                .orElseThrow(() -> new ReglaNegocioException(
                        "El vuelo no tiene un requerimiento para el cargo " + form.getCargo()
                                + ". Defínelo primero."));
        long yaAsignados = delVuelo.stream().filter(a -> a.getCargo() == form.getCargo()).count();
        if (yaAsignados >= req.getCantidad()) {
            throw new ReglaNegocioException("El cargo " + form.getCargo() + " ya está completo ("
                    + req.getCantidad() + " de " + req.getCantidad() + ").");
        }

        // Solapes y cumplimiento (licencias y horas): se reportan todos los motivos juntos
        List<String> motivos = new ArrayList<>();
        for (AsignacionTripulacion otra : asignaciones.findByTripulanteId(t.getId())) {
            Vuelo o = otra.getVuelo();
            if (o.getEstado() != EstadoVuelo.CANCELADO && !o.getId().equals(v.getId())
                    && o.getSalidaUtc().isBefore(v.getLlegadaUtc())
                    && o.getLlegadaUtc().isAfter(v.getSalidaUtc())) {
                motivos.add(t.getNombre() + ": se solapa con el vuelo " + o.getCodigo()
                        + " (" + o.getSalidaUtc() + " a " + o.getLlegadaUtc() + " UTC).");
            }
        }
        motivos.addAll(cumplimiento.motivosIncumplimiento(t, v));
        if (!motivos.isEmpty()) {
            throw new ReglaNegocioException("No se puede asignar. " + String.join(" ", motivos));
        }

        AsignacionTripulacion a = new AsignacionTripulacion();
        a.setVuelo(v);
        a.setTripulante(t);
        a.setCargo(form.getCargo());
        asignaciones.save(a);

        auditoria.registrar(actorId, "TRIPULANTE_ASIGNADO", "Vuelo",
                v.getCodigo() + ": " + t.getNombre() + " como " + form.getCargo());
        notificaciones.notificar(t.getId(), v, "Asignación al vuelo " + v.getCodigo(),
                "Fuiste asignado como " + form.getCargo() + " al vuelo " + v.getCodigo() + " ("
                        + v.getOrigen().getCodigo() + " → " + v.getDestino().getCodigo() + "). "
                        + descripcionSalida(v) + " El vuelo aún debe recibir la aprobación operativa del despachador.");
    }

    @Transactional
    public void quitarAsignacion(Long vueloId, Long asignacionId, Long actorId) {
        Vuelo v = vueloModificable(vueloId);
        AsignacionTripulacion a = asignaciones.findById(asignacionId)
                .filter(x -> x.getVuelo().getId().equals(vueloId))
                .orElseThrow(() -> new ReglaNegocioException("La asignación no existe."));
        Usuario t = a.getTripulante();
        asignaciones.delete(a);
        auditoria.registrar(actorId, "TRIPULANTE_DESASIGNADO", "Vuelo",
                v.getCodigo() + ": " + t.getNombre() + " (" + a.getCargo() + ")");
        revertirSiIncompleto(v, actorId);
        notificaciones.notificar(t.getId(), v, "Desasignación del vuelo " + v.getCodigo(),
                "Fuiste retirado del vuelo " + v.getCodigo() + " (" + v.getOrigen().getCodigo() + " → "
                        + v.getDestino().getCodigo() + ").");
    }

    // ---------- internos ----------

    private Vuelo vueloModificable(Long vueloId) {
        Vuelo v = vuelos.findById(vueloId).orElseThrow(() -> new ReglaNegocioException("El vuelo no existe."));
        if (v.getEstado() == EstadoVuelo.APROBADO || v.getEstado() == EstadoVuelo.CANCELADO) {
            throw new ReglaNegocioException("El vuelo está " + v.getEstado().name().toLowerCase()
                    + ": no se puede modificar su tripulación.");
        }
        return v;
    }

    /** Si el vuelo ya estaba en validacion/bloqueado y la tripulacion deja de estar completa, vuelve a PROGRAMADO. */
    private void revertirSiIncompleto(Vuelo v, Long actorId) {
        boolean enRevision = v.getEstado() == EstadoVuelo.EN_VALIDACION || v.getEstado() == EstadoVuelo.BLOQUEADO_CLIMA;
        if (enRevision && !faltantes(v.getId()).isEmpty()) {
            v.setEstado(EstadoVuelo.PROGRAMADO);
            vuelos.save(v);
            auditoria.registrar(actorId, "VUELO_REGRESADO_A_PROGRAMADO", "Vuelo",
                    v.getCodigo() + ": la tripulación quedó incompleta.");
        }
    }

    private String descripcionSalida(Vuelo v) {
        String zona = v.getOrigen().getZonaHoraria();
        return "Salida: " + v.getSalidaUtc().toString().replace('T', ' ') + " UTC / "
                + TiempoUtil.utcALocal(v.getSalidaUtc(), zona).toString().replace('T', ' ')
                + " hora local de " + v.getOrigen().getCiudad() + " (" + zona + ").";
    }
}