package co.edu.uts.aerocontrol.service;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.aerocontrol.dto.HorasForm;
import co.edu.uts.aerocontrol.dto.LicenciaForm;
import co.edu.uts.aerocontrol.dto.LicenciaVista;
import co.edu.uts.aerocontrol.dto.ResumenTripulante;
import co.edu.uts.aerocontrol.exception.ReglaNegocioException;
import co.edu.uts.aerocontrol.model.HoraVuelo;
import co.edu.uts.aerocontrol.model.Licencia;
import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.model.enums.EstadoLicencia;
import co.edu.uts.aerocontrol.model.enums.Rol;
import co.edu.uts.aerocontrol.model.enums.TipoLicencia;
import co.edu.uts.aerocontrol.repository.HoraVueloRepository;
import co.edu.uts.aerocontrol.repository.LicenciaRepository;
import co.edu.uts.aerocontrol.repository.UsuarioRepository;

/**
 * HU-05 (vigencia de licencias) y HU-06 (limite legal de horas) para el Gestor de Licencias.
 * Las reglas de cumplimiento frente a un vuelo siguen viviendo en CumplimientoService (se reutilizan los limites).
 */
@Service
public class LicenciaService {

    private static final int DIAS_POR_VENCER = 30;

    private final UsuarioRepository usuarios;
    private final LicenciaRepository licencias;
    private final HoraVueloRepository horas;
    private final CumplimientoService cumplimiento;
    private final AuditoriaService auditoria;

    public LicenciaService(UsuarioRepository usuarios, LicenciaRepository licencias, HoraVueloRepository horas,
                           CumplimientoService cumplimiento, AuditoriaService auditoria) {
        this.usuarios = usuarios;
        this.licencias = licencias;
        this.horas = horas;
        this.cumplimiento = cumplimiento;
        this.auditoria = auditoria;
    }

    // ---------- consultas ----------

    @Transactional(readOnly = true)
    public List<ResumenTripulante> resumen() {
        return usuarios.findByRol(Rol.PILOTO).stream()
                .filter(Usuario::isActivo)
                .sorted(Comparator.comparing(Usuario::getNombre))
                .map(this::resumenDe)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResumenTripulante resumen(Long tripulanteId) {
        return resumenDe(tripulante(tripulanteId));
    }

    @Transactional(readOnly = true)
    public Usuario tripulante(Long id) {
        return usuarios.findById(id)
                .filter(u -> u.getRol() == Rol.PILOTO)
                .orElseThrow(() -> new ReglaNegocioException("El tripulante no existe."));
    }

    @Transactional(readOnly = true)
    public List<LicenciaVista> licencias(Long tripulanteId) {
        return licencias.findByTripulanteId(tripulanteId).stream()
                .sorted(Comparator.comparing((Licencia l) -> l.getTipo().ordinal())
                        .thenComparing(Licencia::getFechaVencimiento, Comparator.reverseOrder()))
                .map(l -> new LicenciaVista(l, estadoLicencia(l)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HoraVuelo> horas(Long tripulanteId) {
        return horas.findByTripulanteIdOrderByFechaDescIdDesc(tripulanteId);
    }

    // ---------- HU-05: licencias ----------

    @Transactional
    public void registrarLicencia(Long tripulanteId, LicenciaForm form, Long actorId) {
        Usuario t = tripulante(tripulanteId);
        if (!form.getFechaVencimiento().isAfter(form.getFechaEmision())) {
            throw new ReglaNegocioException("El vencimiento debe ser posterior a la emisión.");
        }
        Licencia l = new Licencia();
        l.setTripulante(t);
        l.setTipo(form.getTipo());
        l.setNumero(form.getNumero().trim());
        l.setFechaEmision(form.getFechaEmision());
        l.setFechaVencimiento(form.getFechaVencimiento());
        l.setValidada(false);
        licencias.save(l);
        auditoria.registrar(actorId, "LICENCIA_REGISTRADA", "Licencia",
                t.getNombre() + ": " + l.getTipo() + " " + l.getNumero() + " vence " + l.getFechaVencimiento());
    }

    @Transactional
    public void validar(Long tripulanteId, Long licenciaId, Long actorId) {
        Licencia l = deTripulante(tripulanteId, licenciaId);
        if (l.isValidada()) {
            throw new ReglaNegocioException("La licencia ya está validada.");
        }
        if (l.getFechaVencimiento().isBefore(hoy())) {
            throw new ReglaNegocioException("No se puede validar una licencia vencida (venció el "
                    + l.getFechaVencimiento() + ").");
        }
        l.setValidada(true);
        l.setValidadaPor(usuarios.getReferenceById(actorId));
        licencias.save(l);
        auditoria.registrar(actorId, "LICENCIA_VALIDADA", "Licencia",
                l.getTripulante().getNombre() + ": " + l.getTipo() + " " + l.getNumero());
    }

    @Transactional
    public void revocar(Long tripulanteId, Long licenciaId, Long actorId) {
        Licencia l = deTripulante(tripulanteId, licenciaId);
        if (!l.isValidada()) {
            throw new ReglaNegocioException("La licencia no está validada.");
        }
        l.setValidada(false);
        l.setValidadaPor(null);
        licencias.save(l);
        auditoria.registrar(actorId, "LICENCIA_REVOCADA", "Licencia",
                l.getTripulante().getNombre() + ": " + l.getTipo() + " " + l.getNumero());
    }

    @Transactional
    public void eliminar(Long tripulanteId, Long licenciaId, Long actorId) {
        Licencia l = deTripulante(tripulanteId, licenciaId);
        if (l.isValidada()) {
            throw new ReglaNegocioException("No se puede eliminar una licencia validada: revoca la validación primero.");
        }
        licencias.delete(l);
        auditoria.registrar(actorId, "LICENCIA_ELIMINADA", "Licencia",
                l.getTripulante().getNombre() + ": " + l.getTipo() + " " + l.getNumero());
    }

    // ---------- HU-06: horas acumuladas ----------

    /** Registra horas de vuelo. Devuelve true si, con ellas, el tripulante supera algun limite legal. */
    @Transactional
    public boolean registrarHoras(Long tripulanteId, HorasForm form, Long actorId) {
        Usuario t = tripulante(tripulanteId);
        if (form.getFecha().isAfter(hoy())) {
            throw new ReglaNegocioException("La fecha no puede ser futura.");
        }
        HoraVuelo h = new HoraVuelo();
        h.setTripulante(t);
        h.setFecha(form.getFecha());
        h.setHoras(form.getHoras());
        horas.save(h);
        auditoria.registrar(actorId, "HORAS_REGISTRADAS", "HoraVuelo",
                t.getNombre() + ": " + form.getHoras() + " h el " + form.getFecha());
        ResumenTripulante r = resumenDe(t);
        return r.isExcede28() || r.isExcede365();
    }

    // ---------- internos ----------

    private ResumenTripulante resumenDe(Usuario t) {
        List<Licencia> ls = licencias.findByTripulanteId(t.getId());
        return new ResumenTripulante(t,
                estadoTipo(ls, TipoLicencia.MEDICA), estadoTipo(ls, TipoLicencia.TECNICA),
                cumplimiento.acumuladas(t.getId(), 28), cumplimiento.acumuladas(t.getId(), 365),
                cumplimiento.getLimite28(), cumplimiento.getLimite365());
    }

    private Licencia deTripulante(Long tripulanteId, Long licenciaId) {
        return licencias.findById(licenciaId)
                .filter(l -> l.getTripulante().getId().equals(tripulanteId))
                .orElseThrow(() -> new ReglaNegocioException("La licencia no existe."));
    }

    /** Estado del tipo de licencia: se toma la licencia validada que vence mas tarde. */
    private EstadoLicencia estadoTipo(List<Licencia> todas, TipoLicencia tipo) {
        List<Licencia> deTipo = todas.stream().filter(l -> l.getTipo() == tipo).toList();
        if (deTipo.isEmpty()) {
            return EstadoLicencia.SIN_REGISTRO;
        }
        return deTipo.stream()
                .filter(Licencia::isValidada)
                .max(Comparator.comparing(Licencia::getFechaVencimiento))
                .map(this::estadoLicencia)
                .orElse(EstadoLicencia.SIN_VALIDAR);
    }

    private EstadoLicencia estadoLicencia(Licencia l) {
        if (!l.isValidada()) {
            return EstadoLicencia.SIN_VALIDAR;
        }
        LocalDate hoy = hoy();
        if (l.getFechaVencimiento().isBefore(hoy)) {
            return EstadoLicencia.VENCIDA;
        }
        if (!l.getFechaVencimiento().isAfter(hoy.plusDays(DIAS_POR_VENCER))) {
            return EstadoLicencia.POR_VENCER;
        }
        return EstadoLicencia.VIGENTE;
    }

    private LocalDate hoy() {
        return LocalDate.now(ZoneOffset.UTC);
    }
}
