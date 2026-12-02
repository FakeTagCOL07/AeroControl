package co.edu.uts.aerocontrol.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.aerocontrol.model.Licencia;
import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.model.Vuelo;
import co.edu.uts.aerocontrol.model.enums.TipoLicencia;
import co.edu.uts.aerocontrol.repository.HoraVueloRepository;
import co.edu.uts.aerocontrol.repository.LicenciaRepository;

/**
 * Reglas de cumplimiento de un tripulante frente a un vuelo (HU-05 y HU-06):
 * - Licencia vigente = validada y fechaVencimiento >= fecha de salida (UTC) del vuelo. Se exigen MEDICA y TECNICA.
 * - Horas: acumuladas a hoy (28 y 365 dias) + duracion del vuelo no deben superar los limites configurados.
 */
@Service
public class CumplimientoService {

    private final LicenciaRepository licencias;
    private final HoraVueloRepository horas;
    private final double limite28;
    private final double limite365;

    public CumplimientoService(LicenciaRepository licencias, HoraVueloRepository horas,
                               @Value("${aerocontrol.horas.limite-28-dias:100}") double limite28,
                               @Value("${aerocontrol.horas.limite-365-dias:1000}") double limite365) {
        this.licencias = licencias;
        this.horas = horas;
        this.limite28 = limite28;
        this.limite365 = limite365;
    }

    public double getLimite28() {
        return limite28;
    }

    public double getLimite365() {
        return limite365;
    }

    /** Horas de vuelo acumuladas en los ultimos "dias" dias (hasta hoy, UTC). */
    @Transactional(readOnly = true)
    public double acumuladas(Long tripulanteId, int dias) {
        LocalDate desde = LocalDate.now(ZoneOffset.UTC).minusDays(dias);
        return horas.totalHorasDesde(tripulanteId, desde);
    }

    /** Lista de motivos por los que el tripulante NO cumple para el vuelo. Vacia = cumple. */
    @Transactional(readOnly = true)
    public List<String> motivosIncumplimiento(Usuario t, Vuelo v) {
        List<String> motivos = new ArrayList<>();
        motivos.addAll(motivosLicencias(t, v));
        motivos.addAll(motivosHoras(t, v));
        return motivos;
    }

    @Transactional(readOnly = true)
    public List<String> motivosLicencias(Usuario t, Vuelo v) {
        List<String> motivos = new ArrayList<>();
        LocalDate fechaSalida = v.getSalidaUtc().toLocalDate();
        List<Licencia> todas = licencias.findByTripulanteId(t.getId());

        for (TipoLicencia tipo : TipoLicencia.values()) {
            List<Licencia> deTipo = todas.stream().filter(l -> l.getTipo() == tipo).toList();
            boolean vigente = deTipo.stream()
                    .anyMatch(l -> l.isValidada() && !l.getFechaVencimiento().isBefore(fechaSalida));
            if (vigente) {
                continue;
            }
            if (deTipo.isEmpty()) {
                motivos.add(t.getNombre() + ": no tiene licencia " + tipo + " registrada.");
            } else if (deTipo.stream().noneMatch(Licencia::isValidada)) {
                motivos.add(t.getNombre() + ": su licencia " + tipo + " no ha sido validada.");
            } else {
                LocalDate vence = deTipo.stream().filter(Licencia::isValidada)
                        .map(Licencia::getFechaVencimiento).max(LocalDate::compareTo).orElse(null);
                motivos.add(t.getNombre() + ": su licencia " + tipo + " vence el " + vence
                        + ", antes de la salida del vuelo (" + fechaSalida + ").");
            }
        }
        return motivos;
    }

    @Transactional(readOnly = true)
    public List<String> motivosHoras(Usuario t, Vuelo v) {
        List<String> motivos = new ArrayList<>();
        double duracion = Duration.between(v.getSalidaUtc(), v.getLlegadaUtc()).toMinutes() / 60.0;
        double h28 = acumuladas(t.getId(), 28);
        double h365 = acumuladas(t.getId(), 365);

        if (h28 + duracion > limite28) {
            motivos.add(String.format("%s: excede el límite de %.0f h en 28 días (acumula %.1f h + %.1f h del vuelo).",
                    t.getNombre(), limite28, h28, duracion));
        }
        if (h365 + duracion > limite365) {
            motivos.add(String.format("%s: excede el límite de %.0f h en 365 días (acumula %.1f h + %.1f h del vuelo).",
                    t.getNombre(), limite365, h365, duracion));
        }
        return motivos;
    }
}