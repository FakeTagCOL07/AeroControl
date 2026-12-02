package co.edu.uts.aerocontrol.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.aerocontrol.dto.ClimaForm;
import co.edu.uts.aerocontrol.exception.ReglaNegocioException;
import co.edu.uts.aerocontrol.model.Aeropuerto;
import co.edu.uts.aerocontrol.model.ReporteClima;
import co.edu.uts.aerocontrol.model.Vuelo;
import co.edu.uts.aerocontrol.model.enums.EstadoVuelo;
import co.edu.uts.aerocontrol.repository.ReporteClimaRepository;
import co.edu.uts.aerocontrol.repository.UsuarioRepository;
import co.edu.uts.aerocontrol.repository.VueloRepository;

/**
 * HU-07: reportes meteorologicos del despachador y bloqueo automatico.
 * Un reporte es APTO si visibilidad >= minimo y viento <= maximo (configurables en application.properties).
 * Si el ultimo reporte de origen o destino NO es apto, el vuelo pasa a BLOQUEADO_CLIMA; cuando ambos
 * ultimos reportes vuelven a ser aptos, regresa a EN_VALIDACION.
 */
@Service
public class ClimaService {

    private final ReporteClimaRepository reportes;
    private final VueloRepository vuelos;
    private final UsuarioRepository usuarios;
    private final NotificacionService notificaciones;
    private final AuditoriaService auditoria;
    private final double visibilidadMinimaKm;
    private final double vientoMaximoKmh;

    public ClimaService(ReporteClimaRepository reportes, VueloRepository vuelos, UsuarioRepository usuarios,
                        NotificacionService notificaciones, AuditoriaService auditoria,
                        @Value("${aerocontrol.clima.visibilidad-minima-km:5}") double visibilidadMinimaKm,
                        @Value("${aerocontrol.clima.viento-maximo-kmh:50}") double vientoMaximoKmh) {
        this.reportes = reportes;
        this.vuelos = vuelos;
        this.usuarios = usuarios;
        this.notificaciones = notificaciones;
        this.auditoria = auditoria;
        this.visibilidadMinimaKm = visibilidadMinimaKm;
        this.vientoMaximoKmh = vientoMaximoKmh;
    }

    public double getVisibilidadMinimaKm() { return visibilidadMinimaKm; }

    public double getVientoMaximoKmh() { return vientoMaximoKmh; }

    public boolean esApto(double visibilidadKm, double vientoKmh) {
        return visibilidadKm >= visibilidadMinimaKm && vientoKmh <= vientoMaximoKmh;
    }

    // ---------- consultas ----------

    @Transactional(readOnly = true)
    public List<ReporteClima> reportesDe(Long vueloId) {
        return reportes.findByVueloIdOrderByFechaReporteDescIdDesc(vueloId);
    }

    @Transactional(readOnly = true)
    public Optional<ReporteClima> ultimo(Long vueloId, Long aeropuertoId) {
        return reportes.findFirstByVueloIdAndAeropuertoIdOrderByFechaReporteDescIdDesc(vueloId, aeropuertoId);
    }

    /** true si ninguno de los ultimos reportes (origen / destino) es NO apto. Sin reportes = sin bloqueo. */
    @Transactional(readOnly = true)
    public boolean sinBloqueo(Vuelo v) {
        return ultimo(v.getId(), v.getOrigen().getId()).map(ReporteClima::isApto).orElse(true)
                && ultimo(v.getId(), v.getDestino().getId()).map(ReporteClima::isApto).orElse(true);
    }

    /** Motivos por los que el clima NO permite aprobar el vuelo (falta reporte o no es apto). */
    @Transactional(readOnly = true)
    public List<String> motivosClima(Vuelo v) {
        return motivosClima(v, reportesDe(v.getId()));
    }

    /** Igual que motivosClima(v) con los reportes ya cargados (del mas reciente al mas antiguo). */
    public List<String> motivosClima(Vuelo v, List<ReporteClima> reportesDelVuelo) {
        List<String> motivos = new java.util.ArrayList<>();
        for (Aeropuerto a : List.of(v.getOrigen(), v.getDestino())) {
            Optional<ReporteClima> r = reportesDelVuelo.stream()
                    .filter(x -> x.getAeropuerto().getId().equals(a.getId())).findFirst();
            if (r.isEmpty()) {
                motivos.add("Falta el reporte del clima en " + a.getCodigo() + " (" + a.getCiudad() + ").");
            } else if (!r.get().isApto()) {
                motivos.add("El clima en " + a.getCodigo() + " no es apto (" + r.get().getCondicion() + ").");
            }
        }
        return motivos;
    }

    // ---------- registro ----------

    @Transactional
    public ReporteClima registrar(Long vueloId, ClimaForm form, Long actorId) {
        Vuelo v = vuelos.findById(vueloId).orElseThrow(() -> new ReglaNegocioException("El vuelo no existe."));
        if (v.getEstado() != EstadoVuelo.EN_VALIDACION && v.getEstado() != EstadoVuelo.BLOQUEADO_CLIMA) {
            throw new ReglaNegocioException("El clima solo se registra en vuelos en validación o bloqueados por clima "
                    + "(este vuelo está " + v.getEstado().name().toLowerCase().replace('_', ' ') + ").");
        }
        Aeropuerto aeropuerto;
        if (form.getAeropuertoId().equals(v.getOrigen().getId())) {
            aeropuerto = v.getOrigen();
        } else if (form.getAeropuertoId().equals(v.getDestino().getId())) {
            aeropuerto = v.getDestino();
        } else {
            throw new ReglaNegocioException("El aeropuerto debe ser el origen o el destino del vuelo.");
        }

        ReporteClima r = new ReporteClima();
        r.setAeropuerto(aeropuerto);
        r.setVuelo(v);
        r.setCondicion(form.getCondicion().trim());
        r.setVisibilidadKm(form.getVisibilidadKm());
        r.setVientoKmh(form.getVientoKmh());
        r.setTemperaturaC(form.getTemperaturaC());
        r.setApto(esApto(form.getVisibilidadKm(), form.getVientoKmh()));
        String obs = form.getObservaciones();
        r.setObservaciones(obs == null || obs.isBlank() ? null : obs.trim());
        r.setRegistradoPor(usuarios.getReferenceById(actorId));
        r = reportes.save(r);

        auditoria.registrar(actorId, "CLIMA_REGISTRADO", "Vuelo",
                v.getCodigo() + " " + aeropuerto.getCodigo() + ": " + r.getCondicion()
                        + ", vis " + r.getVisibilidadKm() + " km, viento " + r.getVientoKmh() + " km/h -> "
                        + (r.isApto() ? "APTO" : "NO APTO"));

        aplicarBloqueo(v, actorId);
        return r;
    }

    /** Ajusta el estado del vuelo segun sus ultimos reportes. Llamar solo con el vuelo EN_VALIDACION o BLOQUEADO_CLIMA. */
    @Transactional
    public void aplicarBloqueo(Vuelo v, Long actorId) {
        boolean ok = sinBloqueo(v);
        if (!ok && v.getEstado() == EstadoVuelo.EN_VALIDACION) {
            v.setEstado(EstadoVuelo.BLOQUEADO_CLIMA);
            vuelos.save(v);
            auditoria.registrar(actorId, "VUELO_BLOQUEADO_CLIMA", "Vuelo", v.getCodigo() + ": clima no apto.");
            notificaciones.notificarInvolucrados(v, "Vuelo " + v.getCodigo() + " bloqueado por clima",
                    "El vuelo " + v.getCodigo() + " (" + v.getOrigen().getCodigo() + " → " + v.getDestino().getCodigo()
                            + ") fue bloqueado automáticamente: las condiciones meteorológicas no son aptas.");
        } else if (ok && v.getEstado() == EstadoVuelo.BLOQUEADO_CLIMA) {
            v.setEstado(EstadoVuelo.EN_VALIDACION);
            vuelos.save(v);
            auditoria.registrar(actorId, "VUELO_DESBLOQUEADO_CLIMA", "Vuelo", v.getCodigo() + ": clima apto de nuevo.");
            notificaciones.notificarInvolucrados(v, "Vuelo " + v.getCodigo() + " desbloqueado",
                    "El clima del vuelo " + v.getCodigo() + " volvió a ser apto. Sigue en validación operativa.");
        }
    }
}
