package co.edu.uts.aerocontrol.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.aerocontrol.dto.ResumenTripulante;
import co.edu.uts.aerocontrol.dto.SeguimientoVuelo;
import co.edu.uts.aerocontrol.model.Aeropuerto;
import co.edu.uts.aerocontrol.model.ReporteClima;
import co.edu.uts.aerocontrol.model.enums.EstadoLicencia;
import co.edu.uts.aerocontrol.model.enums.Rol;
import co.edu.uts.aerocontrol.repository.AeropuertoRepository;
import co.edu.uts.aerocontrol.repository.AsignacionTripulacionRepository;
import co.edu.uts.aerocontrol.repository.ReporteClimaRepository;
import co.edu.uts.aerocontrol.repository.UsuarioRepository;
import co.edu.uts.aerocontrol.security.UsuarioSesion;

/**
 * Estadísticas del panel. Todo sale de la base de datos (vuelos, licencias, horas, clima, usuarios);
 * si no hay registros devuelve ceros y las pantallas muestran el estado vacío.
 */
@Service
public class EstadisticasService {

    private static final Locale ES = new Locale("es", "CO");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final SeguimientoService seguimiento;
    private final LicenciaService licenciaService;
    private final ReporteClimaRepository reportes;
    private final AeropuertoRepository aeropuertos;
    private final UsuarioRepository usuarios;
    private final AsignacionTripulacionRepository asignaciones;

    public EstadisticasService(SeguimientoService seguimiento, LicenciaService licenciaService,
                               ReporteClimaRepository reportes, AeropuertoRepository aeropuertos,
                               UsuarioRepository usuarios, AsignacionTripulacionRepository asignaciones) {
        this.seguimiento = seguimiento;
        this.licenciaService = licenciaService;
        this.reportes = reportes;
        this.aeropuertos = aeropuertos;
        this.usuarios = usuarios;
        this.asignaciones = asignaciones;
    }

    // =====================================================================
    // Resumen para las gráficas (periodo: dia | semana | mes)
    // =====================================================================
    @Transactional(readOnly = true)
    public Map<String, Object> resumen(String periodo, UsuarioSesion sesion) {
        String p = periodo == null ? "semana" : periodo.toLowerCase(Locale.ROOT);
        if (!p.equals("dia") && !p.equals("mes")) {
            p = "semana";
        }
        LocalDate hoy = LocalDate.now(ZoneOffset.UTC);
        LocalDateTime desde;
        LocalDateTime hasta;
        LocalDateTime desdeAnt;
        int buckets;
        List<String> etiquetas = new ArrayList<>();
        String nombreActual;
        String nombreAnterior;

        switch (p) {
            case "dia" -> {
                desde = hoy.atStartOfDay();
                hasta = desde.plusDays(1);
                desdeAnt = desde.minusDays(1);
                buckets = 24;
                for (int h = 0; h < 24; h++) {
                    etiquetas.add(String.format("%02dh", h));
                }
                nombreActual = "Hoy";
                nombreAnterior = "Ayer";
            }
            case "mes" -> {
                desde = hoy.withDayOfMonth(1).atStartOfDay();
                hasta = desde.plusMonths(1);
                desdeAnt = desde.minusMonths(1);
                buckets = YearMonth.from(hoy).lengthOfMonth();
                for (int d = 1; d <= buckets; d++) {
                    etiquetas.add(String.valueOf(d));
                }
                nombreActual = "Este mes";
                nombreAnterior = "Mes anterior";
            }
            default -> {
                desde = hoy.with(DayOfWeek.MONDAY).atStartOfDay();
                hasta = desde.plusDays(7);
                desdeAnt = desde.minusDays(7);
                buckets = 7;
                for (int d = 0; d < 7; d++) {
                    LocalDate dia = desde.toLocalDate().plusDays(d);
                    etiquetas.add(dia.getDayOfWeek().getDisplayName(TextStyle.SHORT, ES) + " " + dia.getDayOfMonth());
                }
                nombreActual = "Esta semana";
                nombreAnterior = "Semana anterior";
            }
        }
        LocalDateTime hastaAnt = desde;

        List<SeguimientoVuelo> todos = seguimiento.listar();
        if (sesion.getRol() == Rol.PILOTO) {
            // El dashboard del piloto solo agrega vuelos a los que está asignado.
            var idsPropios = asignaciones.findByTripulanteId(sesion.getId()).stream()
                    .map(a -> a.getVuelo().getId()).collect(java.util.stream.Collectors.toSet());
            todos = todos.stream().filter(v -> idsPropios.contains(v.getId())).toList();
        }
        boolean porHora = p.equals("dia");

        long[] actual = new long[buckets];
        long[] anterior = new long[buckets];
        List<SeguimientoVuelo> enActual = new ArrayList<>();
        List<SeguimientoVuelo> enAnterior = new ArrayList<>();
        for (SeguimientoVuelo v : todos) {
            LocalDateTime s = v.getSalidaUtc();
            if (!s.isBefore(desde) && s.isBefore(hasta)) {
                enActual.add(v);
                if (!v.isCancelado()) {
                    int i = indice(s, desde, porHora);
                    if (i >= 0 && i < buckets) {
                        actual[i]++;
                    }
                }
            } else if (!s.isBefore(desdeAnt) && s.isBefore(hastaAnt)) {
                enAnterior.add(v);
                if (!v.isCancelado()) {
                    int i = indice(s, desdeAnt, porHora);
                    if (i >= 0 && i < buckets) {
                        anterior[i]++;
                    }
                }
            }
        }
        long totalActual = sumar(actual);
        long totalAnterior = sumar(anterior);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("periodo", p);
        r.put("generado", LocalDateTime.now(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("HH:mm:ss")) + " UTC");

        // --- Vuelos por periodo (con comparación) ---
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("labels", etiquetas);
        v.put("actual", actual);
        v.put("anterior", anterior);
        v.put("nombreActual", nombreActual);
        v.put("nombreAnterior", nombreAnterior);
        v.put("totalActual", totalActual);
        v.put("totalAnterior", totalAnterior);
        v.put("variacion", variacion(totalActual, totalAnterior));
        r.put("vuelos", v);

        // --- Estado de vuelos (todos los registros) ---
        String[] ordenEstados = {"Programados", "En validación", "Aprobados", "En vuelo", "Aterrizados", "Retenidos", "Cancelados"};
        Map<String, Long> conteo = new LinkedHashMap<>();
        for (String e : ordenEstados) {
            conteo.put(e, 0L);
        }
        for (SeguimientoVuelo sv : todos) {
            conteo.merge(categoria(sv), 1L, Long::sum);
        }
        Map<String, Object> est = new LinkedHashMap<>();
        est.put("labels", new ArrayList<>(conteo.keySet()));
        est.put("valores", new ArrayList<>(conteo.values()));
        est.put("total", todos.size());
        r.put("estados", est);

        // --- Rendimiento operativo del periodo vs anterior ---
        r.put("rendimiento", Map.of(
                "actual", rendimiento(enActual),
                "anterior", rendimiento(enAnterior),
                "nombreActual", nombreActual,
                "nombreAnterior", nombreAnterior));

        // --- Licencias y horas (el piloto solo ve lo suyo) ---
        List<ResumenTripulante> res = licenciaService.resumen();
        if (sesion.getRol() == Rol.PILOTO) {
            res = res.stream().filter(x -> x.getTripulante().getId().equals(sesion.getId())).toList();
        }
        long vig = 0, por = 0, ven = 0, sin = 0;
        for (ResumenTripulante x : res) {
            for (EstadoLicencia e : new EstadoLicencia[]{x.getMedica(), x.getTecnica()}) {
                switch (e) {
                    case VIGENTE -> vig++;
                    case POR_VENCER -> por++;
                    case VENCIDA -> ven++;
                    default -> sin++;
                }
            }
        }
        long totalLic = vig + por + ven + sin;
        Map<String, Object> lic = new LinkedHashMap<>();
        lic.put("labels", List.of("Vigentes", "Por vencer", "Vencidas", "Sin validar"));
        lic.put("valores", List.of(vig, por, ven, sin));
        lic.put("total", totalLic);
        lic.put("cumplimiento", totalLic == 0 ? 0.0 : redondear(vig * 100.0 / totalLic));
        r.put("licencias", lic);

        List<ResumenTripulante> porHoras = res.stream()
                .sorted(Comparator.comparingDouble(ResumenTripulante::getHoras365).reversed())
                .limit(10).toList();
        Map<String, Object> hrs = new LinkedHashMap<>();
        hrs.put("labels", porHoras.stream().map(x -> x.getTripulante().getNombre()).toList());
        hrs.put("horas28", porHoras.stream().map(x -> redondear(x.getHoras28())).toList());
        hrs.put("horas365", porHoras.stream().map(x -> redondear(x.getHoras365())).toList());
        hrs.put("limite28", res.isEmpty() ? 0 : res.get(0).getLimite28());
        hrs.put("limite365", res.isEmpty() ? 0 : res.get(0).getLimite365());
        r.put("horas", hrs);

        // --- Clima: última condición por aeropuerto ---
        List<Map<String, Object>> clima = new ArrayList<>();
        for (Aeropuerto a : aeropuertos.findAll()) {
            ReporteClima rc = reportes.findFirstByAeropuertoIdOrderByFechaReporteDescIdDesc(a.getId()).orElse(null);
            if (rc == null) {
                continue;
            }
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("codigo", a.getCodigo());
            c.put("ciudad", a.getCiudad());
            c.put("temperatura", rc.getTemperaturaC());
            c.put("viento", rc.getVientoKmh());
            c.put("visibilidad", rc.getVisibilidadKm());
            c.put("condicion", rc.getCondicion());
            c.put("apto", rc.isApto());
            c.put("fecha", rc.getFechaReporte().format(FECHA));
            clima.add(c);
        }
        r.put("clima", clima);

        // --- Indicadores ---
        long aptos = res.stream().filter(ResumenTripulante::isApto).count();
        Map<String, Object> k = new LinkedHashMap<>();
        k.put("enVuelo", todos.stream().filter(SeguimientoVuelo::isEnVuelo).count());
        k.put("retenidos", todos.stream().filter(SeguimientoVuelo::isRetenido).count());
        k.put("tripulantes", res.size());
        k.put("tripulantesAptos", aptos);
        k.put("aptosPct", res.isEmpty() ? 0.0 : redondear(aptos * 100.0 / res.size()));
        r.put("kpis", k);

        // --- Usuarios por rol (solo administrador) ---
        if (sesion.getRol() == Rol.ADMINISTRADOR) {
            List<String> rl = new ArrayList<>();
            List<Long> rv = new ArrayList<>();
            for (Rol rol : Rol.values()) {
                rl.add(rol.getEtiqueta());
                rv.add(usuarios.countByRol(rol));
            }
            r.put("usuariosPorRol", Map.of("labels", rl, "valores", rv));
        }

        r.put("alertas", alertas(todos, res, sesion));
        return r;
    }

    // =====================================================================
    // Calendario mensual (vuelos del mes)
    // =====================================================================
    @Transactional(readOnly = true)
    public Map<String, Object> calendario(String mes) {
        YearMonth ym;
        try {
            ym = mes == null || mes.isBlank() ? YearMonth.now(ZoneOffset.UTC) : YearMonth.parse(mes);
        } catch (Exception e) {
            ym = YearMonth.now(ZoneOffset.UTC);
        }
        final YearMonth y = ym;
        List<Map<String, Object>> lista = new ArrayList<>();
        for (SeguimientoVuelo v : seguimiento.listar()) {
            if (YearMonth.from(v.getSalidaUtc()).equals(y)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", v.getId());
                m.put("codigo", v.getCodigo());
                m.put("ruta", v.getOrigenCodigo() + "→" + v.getDestinoCodigo());
                m.put("dia", v.getSalidaUtc().getDayOfMonth());
                m.put("hora", v.getSalidaUtc().format(DateTimeFormatter.ofPattern("HH:mm")));
                m.put("estado", v.getEstado().name());
                m.put("fase", v.getFase());
                lista.add(m);
            }
        }
        lista.sort(Comparator.comparing((Map<String, Object> m) -> (Integer) m.get("dia"))
                .thenComparing(m -> (String) m.get("hora")));
        LocalDate hoy = LocalDate.now(ZoneOffset.UTC);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("mes", y.toString());
        r.put("titulo", y.getMonth().getDisplayName(TextStyle.FULL, ES) + " " + y.getYear());
        r.put("primerDia", y.atDay(1).getDayOfWeek().getValue());
        r.put("diasMes", y.lengthOfMonth());
        r.put("hoy", YearMonth.from(hoy).equals(y) ? hoy.getDayOfMonth() : 0);
        r.put("vuelos", lista);
        return r;
    }

    // =====================================================================
    // Datos del radar (mapa interactivo)
    // =====================================================================
    @Transactional(readOnly = true)
    public Map<String, Object> mapa(UsuarioSesion sesion) {
        List<Map<String, Object>> aps = new ArrayList<>();
        for (Aeropuerto a : aeropuertos.findAll()) {
            if (a.getLatitud() == null || a.getLongitud() == null) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("codigo", a.getCodigo());
            m.put("nombre", a.getNombre());
            m.put("ciudad", a.getCiudad());
            m.put("lat", a.getLatitud());
            m.put("lon", a.getLongitud());
            aps.add(m);
        }
        List<Map<String, Object>> vs = new ArrayList<>();
        var vuelosSeguimiento = seguimiento.listar();
        if (sesion.getRol() == Rol.PILOTO) {
            var idsPropios = asignaciones.findByTripulanteId(sesion.getId()).stream()
                    .map(a -> a.getVuelo().getId()).collect(java.util.stream.Collectors.toSet());
            vuelosSeguimiento = vuelosSeguimiento.stream().filter(v -> idsPropios.contains(v.getId())).toList();
        }
        for (SeguimientoVuelo v : vuelosSeguimiento) {
            if (v.isCancelado()) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("codigo", v.getCodigo());
            m.put("origen", v.getOrigenCodigo());
            m.put("destino", v.getDestinoCodigo());
            m.put("salidaMs", v.getSalidaUtc().toInstant(ZoneOffset.UTC).toEpochMilli());
            m.put("llegadaMs", v.getLlegadaUtc().toInstant(ZoneOffset.UTC).toEpochMilli());
            m.put("estado", v.getEstado().name());
            m.put("fase", v.getFase());
            m.put("color", v.getColor());
            m.put("etapa", v.getEtapa());
            m.put("retenido", v.isRetenido());
            vs.add(m);
        }
        return Map.of("aeropuertos", aps, "vuelos", vs);
    }

    // =====================================================================
    // Utilidades
    // =====================================================================
    private List<Map<String, Object>> alertas(List<SeguimientoVuelo> vuelos, List<ResumenTripulante> res, UsuarioSesion s) {
        List<Map<String, Object>> a = new ArrayList<>();
        Rol rol = s.getRol();
        for (SeguimientoVuelo v : vuelos) {
            if (v.isRetenido()) {
                a.add(alerta("danger", "cloud-lightning-rain", "Vuelo " + v.getCodigo() + " retenido por clima",
                        v.getOrigenCodigo() + " → " + v.getDestinoCodigo() + " · " + v.getUbicacion(), enlaceVuelo(rol, v.getId())));
            }
        }
        if (rol == Rol.DESPACHADOR || rol == Rol.PLANIFICADOR_RUTAS || rol == Rol.ADMINISTRADOR) {
            for (SeguimientoVuelo v : vuelos) {
                if (v.getEstado() == co.edu.uts.aerocontrol.model.enums.EstadoVuelo.EN_VALIDACION) {
                    a.add(alerta("warning", "hourglass-split", "Vuelo " + v.getCodigo() + " espera validación",
                            "Sale " + v.getSalidaUtc().format(FECHA) + " UTC", enlaceVuelo(rol, v.getId())));
                }
            }
        }
        for (ResumenTripulante x : res) {
            String nombre = x.getTripulante().getNombre();
            String enlace = rol == Rol.GESTOR_LICENCIAS ? "/licencias/tripulantes/" + x.getTripulante().getId() : null;
            licenciaAlerta(a, "médica", x.getMedica(), nombre, enlace);
            licenciaAlerta(a, "técnica", x.getTecnica(), nombre, enlace);
            if (x.isExcede28() || x.isExcede365()) {
                a.add(alerta("danger", "speedometer2", nombre + " excede el límite legal de horas",
                        "28 días: " + redondear(x.getHoras28()) + " h · 365 días: " + redondear(x.getHoras365()) + " h", enlace));
            } else if (x.getPorcentaje28() >= 85) {
                a.add(alerta("warning", "speedometer", nombre + " cerca del límite de horas",
                        x.getPorcentaje28() + " % del límite de 28 días", enlace));
            }
        }
        return a.size() > 12 ? new ArrayList<>(a.subList(0, 12)) : a;
    }

    private void licenciaAlerta(List<Map<String, Object>> a, String tipo, EstadoLicencia e, String nombre, String enlace) {
        if (e == EstadoLicencia.VENCIDA) {
            a.add(alerta("danger", "shield-x", "Licencia " + tipo + " vencida · " + nombre, "No puede ser asignado a vuelos", enlace));
        } else if (e == EstadoLicencia.POR_VENCER) {
            a.add(alerta("warning", "shield-exclamation", "Licencia " + tipo + " por vencer · " + nombre, "Vence en menos de 30 días", enlace));
        } else if (e == EstadoLicencia.SIN_VALIDAR) {
            a.add(alerta("info", "shield", "Licencia " + tipo + " sin validar · " + nombre, "Pendiente de validación del gestor", enlace));
        }
    }

    private static String enlaceVuelo(Rol rol, Long id) {
        return switch (rol) {
            case DESPACHADOR -> "/despacho/vuelos/" + id;
            case PLANIFICADOR_RUTAS -> "/planificador/vuelos/" + id;
            default -> "/seguimiento";
        };
    }

    private static Map<String, Object> alerta(String nivel, String icono, String titulo, String detalle, String enlace) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nivel", nivel);
        m.put("icono", icono);
        m.put("titulo", titulo);
        m.put("detalle", detalle);
        m.put("enlace", enlace);
        return m;
    }

    private static String categoria(SeguimientoVuelo v) {
        if (v.isCancelado()) return "Cancelados";
        if (v.isRetenido()) return "Retenidos";
        if (v.isFinalizado()) return "Aterrizados";
        if (v.isEnVuelo()) return "En vuelo";
        if (v.getEtapa() >= 3) return "Aprobados";
        if (v.getEtapa() == 2) return "En validación";
        return "Programados";
    }

    private static Map<String, Object> rendimiento(List<SeguimientoVuelo> lista) {
        List<SeguimientoVuelo> validos = lista.stream().filter(v -> !v.isCancelado()).toList();
        long total = validos.size();
        long aprobados = validos.stream().filter(v -> v.getEtapa() >= 3 && !v.isRetenido()).count();
        long completados = validos.stream().filter(SeguimientoVuelo::isFinalizado).count();
        long retenidos = validos.stream().filter(SeguimientoVuelo::isRetenido).count();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", total);
        m.put("aprobados", total == 0 ? 0.0 : redondear(aprobados * 100.0 / total));
        m.put("completados", total == 0 ? 0.0 : redondear(completados * 100.0 / total));
        m.put("retenidos", total == 0 ? 0.0 : redondear(retenidos * 100.0 / total));
        return m;
    }

    private static int indice(LocalDateTime t, LocalDateTime desde, boolean porHora) {
        return porHora
                ? (int) ChronoUnit.HOURS.between(desde, t)
                : (int) ChronoUnit.DAYS.between(desde.toLocalDate(), t.toLocalDate());
    }

    private static long sumar(long[] v) {
        long s = 0;
        for (long x : v) {
            s += x;
        }
        return s;
    }

    private static Double variacion(long actual, long anterior) {
        return anterior == 0 ? null : redondear((actual - anterior) * 100.0 / anterior);
    }

    private static double redondear(double d) {
        return Math.round(d * 10.0) / 10.0;
    }
}
