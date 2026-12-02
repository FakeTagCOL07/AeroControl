package co.edu.uts.aerocontrol.util;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

import co.edu.uts.aerocontrol.exception.ReglaNegocioException;

/** Conversiones entre hora local de un aeropuerto y UTC (en BD siempre se guarda UTC). */
public final class TiempoUtil {

    private TiempoUtil() {
    }

    public static ZoneId zona(String zonaHoraria) {
        try {
            return ZoneId.of(zonaHoraria);
        } catch (DateTimeException e) {
            throw new ReglaNegocioException("La zona horaria del aeropuerto no es válida: " + zonaHoraria);
        }
    }

    /** Hora local del aeropuerto -> UTC. */
    public static LocalDateTime localAUtc(LocalDateTime local, String zonaHoraria) {
        return local.atZone(zona(zonaHoraria)).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    /** UTC -> hora local del aeropuerto. */
    public static LocalDateTime utcALocal(LocalDateTime utc, String zonaHoraria) {
        return utc.atZone(ZoneOffset.UTC).withZoneSameInstant(zona(zonaHoraria)).toLocalDateTime();
    }

    /** Etiqueta tipo "UTC-05:00" para la zona en ese instante. */
    public static String etiquetaOffset(LocalDateTime utc, String zonaHoraria) {
        ZonedDateTime z = utc.atZone(ZoneOffset.UTC).withZoneSameInstant(zona(zonaHoraria));
        String id = z.getOffset().getId();
        return "UTC" + ("Z".equals(id) ? "" : id);
    }
}