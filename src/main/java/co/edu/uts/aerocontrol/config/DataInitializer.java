package co.edu.uts.aerocontrol.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import co.edu.uts.aerocontrol.model.Aeropuerto;
import co.edu.uts.aerocontrol.model.CheckinOperativo;
import co.edu.uts.aerocontrol.model.HoraVuelo;
import co.edu.uts.aerocontrol.model.Licencia;
import co.edu.uts.aerocontrol.model.ReporteClima;
import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.model.Vuelo;
import co.edu.uts.aerocontrol.model.enums.EstadoVuelo;
import co.edu.uts.aerocontrol.model.enums.Rol;
import co.edu.uts.aerocontrol.model.enums.TipoLicencia;
import co.edu.uts.aerocontrol.repository.AeropuertoRepository;
import co.edu.uts.aerocontrol.repository.CheckinOperativoRepository;
import co.edu.uts.aerocontrol.repository.ReporteClimaRepository;
import co.edu.uts.aerocontrol.repository.HoraVueloRepository;
import co.edu.uts.aerocontrol.repository.LicenciaRepository;
import co.edu.uts.aerocontrol.repository.UsuarioRepository;
import co.edu.uts.aerocontrol.repository.VueloRepository;

/** Carga datos iniciales (un usuario por rol, aeropuertos, y licencias/horas de ejemplo) si las tablas estan vacias. */
@Component
public class DataInitializer implements CommandLineRunner {


    private final UsuarioRepository usuarios;
    private final AeropuertoRepository aeropuertos;
    private final LicenciaRepository licencias;
    private final HoraVueloRepository horas;
    private final VueloRepository vuelos;
    private final ReporteClimaRepository reportes;
    private final CheckinOperativoRepository checkins;
    private final boolean demoExtra;
    private final String claveDemo;

    public DataInitializer(UsuarioRepository usuarios, AeropuertoRepository aeropuertos,
                           LicenciaRepository licencias, HoraVueloRepository horas, VueloRepository vuelos,
                           ReporteClimaRepository reportes, CheckinOperativoRepository checkins,
                           @Value("${aerocontrol.demo.datos-extra:false}") boolean demoExtra,
                           @Value("${aerocontrol.demo.password:}") String claveDemo) {
        this.usuarios = usuarios;
        this.aeropuertos = aeropuertos;
        this.licencias = licencias;
        this.horas = horas;
        this.vuelos = vuelos;
        this.reportes = reportes;
        this.checkins = checkins;
        this.demoExtra = demoExtra;
        this.claveDemo = claveDemo;
    }

    @Override
    public void run(String... args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        if (usuarios.count() == 0) {
            if (claveDemo == null || claveDemo.isBlank()) {
                throw new IllegalStateException("La base de datos está vacía. Define AEROCONTROL_DEMO_PASSWORD para crear las cuentas iniciales de demostración.");
            }
            String clave = encoder.encode(claveDemo);
            crearUsuario("Administrador", "admin@aerocontrol.com", clave, Rol.ADMINISTRADOR);
            crearUsuario("Planificador de Rutas", "planificador@aerocontrol.com", clave, Rol.PLANIFICADOR_RUTAS);
            crearUsuario("Gestor de Licencias", "licencias@aerocontrol.com", clave, Rol.GESTOR_LICENCIAS);
            crearUsuario("Despachador de Vuelo", "despachador@aerocontrol.com", clave, Rol.DESPACHADOR);
            crearUsuario("Piloto de Prueba", "piloto@aerocontrol.com", clave, Rol.PILOTO);
        }
        if (aeropuertos.count() == 0) {
            aeropuertos.saveAll(List.of(
                crearAeropuerto("BGA", "Aeropuerto Internacional Palonegro", "Bucaramanga", "Colombia"),
                crearAeropuerto("BOG", "Aeropuerto Internacional El Dorado", "Bogota", "Colombia"),
                crearAeropuerto("MDE", "Aeropuerto Internacional Jose Maria Cordova", "Rionegro", "Colombia"),
                crearAeropuerto("CLO", "Aeropuerto Internacional Alfonso Bonilla Aragon", "Cali", "Colombia"),
                crearAeropuerto("CTG", "Aeropuerto Internacional Rafael Nunez", "Cartagena", "Colombia")));
        }
        if (demoExtra && licencias.count() == 0 && claveDemo != null && !claveDemo.isBlank()) {
            sembrarLicenciasYHoras(encoder.encode(claveDemo));
        }
        if (demoExtra && vuelos.count() == 0) {
            sembrarVuelosDemo();
        }
        completarAeropuertos();
        if (demoExtra) {
            if (claveDemo != null && !claveDemo.isBlank()) {
                sembrarDemoExtra(encoder.encode(claveDemo));
            }
        }
    }

    /** Agrega coordenadas (para el mapa) y los aeropuertos que falten. Es idempotente. */
    private void completarAeropuertos() {
        asegurarAeropuerto("BGA", "Aeropuerto Internacional Palonegro", "Bucaramanga", 7.1265, -73.1848);
        asegurarAeropuerto("BOG", "Aeropuerto Internacional El Dorado", "Bogota", 4.7016, -74.1469);
        asegurarAeropuerto("MDE", "Aeropuerto Internacional Jose Maria Cordova", "Rionegro", 6.1645, -75.4231);
        asegurarAeropuerto("CLO", "Aeropuerto Internacional Alfonso Bonilla Aragon", "Cali", 3.5432, -76.3816);
        asegurarAeropuerto("CTG", "Aeropuerto Internacional Rafael Nunez", "Cartagena", 10.4424, -75.5130);
        asegurarAeropuerto("CUC", "Aeropuerto Internacional Camilo Daza", "Cucuta", 7.9276, -72.5115);
        asegurarAeropuerto("SMR", "Aeropuerto Internacional Simon Bolivar", "Santa Marta", 11.1196, -74.2306);
        asegurarAeropuerto("PEI", "Aeropuerto Internacional Matecana", "Pereira", 4.8127, -75.7395);
        asegurarAeropuerto("BAQ", "Aeropuerto Internacional Ernesto Cortissoz", "Barranquilla", 10.8896, -74.7808);
        asegurarAeropuerto("ADZ", "Aeropuerto Internacional Gustavo Rojas Pinilla", "San Andres", 12.5836, -81.7112);
    }

    private void asegurarAeropuerto(String codigo, String nombre, String ciudad, double lat, double lon) {
        Aeropuerto a = aeropuertos.findByCodigo(codigo).orElseGet(() -> crearAeropuerto(codigo, nombre, ciudad, "Colombia"));
        if (a.getLatitud() == null || a.getLongitud() == null) {
            a.setLatitud(lat);
            a.setLongitud(lon);
        }
        aeropuertos.save(a);
    }

    /**
     * DATOS DE DEMOSTRACION (vuelos DM1xx, pilotos 4 y 5, reportes de clima sin vuelo): permiten ver las graficas
     * con informacion. Solo se crean con aerocontrol.demo.datos-extra=true.
     */
    private void sembrarDemoExtra(String claveCodificada) {
        if (vuelos.existsByCodigoIgnoreCase("DM101")) {
            return;
        }
        Usuario planificador = usuarios.findByEmail("planificador@aerocontrol.com").orElse(null);
        Usuario despachador = usuarios.findByEmail("despachador@aerocontrol.com").orElse(null);
        Usuario gestor = usuarios.findByEmail("licencias@aerocontrol.com").orElse(null);
        if (planificador == null || despachador == null || gestor == null) {
            return;
        }
        LocalDateTime ahora = LocalDateTime.now(ZoneOffset.UTC).withSecond(0).withNano(0);
        String[][] plan = {
            // codigo, origen, destino, salida (horas desde ahora), duracion (min), estado
            {"DM101", "BGA", "BOG", "-690", "65", "APROBADO"},
            {"DM102", "BOG", "CTG", "-640", "95", "APROBADO"},
            {"DM103", "MDE", "CLO", "-600", "55", "APROBADO"},
            {"DM104", "BOG", "BGA", "-300", "65", "APROBADO"},
            {"DM105", "CTG", "BOG", "-280", "95", "APROBADO"},
            {"DM106", "CLO", "MDE", "-250", "55", "CANCELADO"},
            {"DM107", "BGA", "CUC", "-200", "45", "APROBADO"},
            {"DM108", "BOG", "SMR", "-190", "90", "APROBADO"},
            {"DM109", "PEI", "BOG", "-170", "50", "APROBADO"},
            {"DM110", "BAQ", "MDE", "-100", "70", "APROBADO"},
            {"DM111", "BOG", "MDE", "-30", "55", "APROBADO"},
            {"DM112", "CUC", "BOG", "-12", "75", "APROBADO"},
            {"DM113", "MDE", "BAQ", "-1", "70", "APROBADO"},
            {"DM114", "BOG", "ADZ", "8", "140", "EN_VALIDACION"},
            {"DM115", "SMR", "BGA", "18", "85", "PROGRAMADO"},
            {"DM116", "BGA", "BAQ", "30", "80", "BLOQUEADO_CLIMA"},
            {"DM117", "CTG", "MDE", "44", "75", "PROGRAMADO"},
            {"DM118", "BOG", "CLO", "60", "60", "APROBADO"},
            {"DM119", "CLO", "BGA", "76", "85", "PROGRAMADO"},
            {"DM120", "PEI", "CTG", "92", "90", "EN_VALIDACION"}
        };
        for (String[] f : plan) {
            LocalDateTime salida = ahora.plusHours(Long.parseLong(f[3]));
            EstadoVuelo estado = EstadoVuelo.valueOf(f[5]);
            crearVuelo(f[0], f[1], f[2], salida, salida.plusMinutes(Long.parseLong(f[4])), estado, planificador);
            if (estado == EstadoVuelo.APROBADO) {
                vuelos.findAll().stream().filter(v -> v.getCodigo().equals(f[0])).findFirst().ifPresent(v -> {
                    CheckinOperativo c = new CheckinOperativo();
                    c.setVuelo(v);
                    c.setDespachador(despachador);
                    c.setAprobado(true);
                    c.setObservaciones("Check-in de demostracion");
                    c.setFecha(v.getSalidaUtc().minusHours(2));
                    checkins.save(c);
                });
            }
        }

        // Pilotos de demostracion con licencias y horas variadas (no tocan los escenarios de piloto@, piloto2@, piloto3@)
        LocalDate hoy = LocalDate.now(ZoneOffset.UTC);
        Usuario p4 = asegurarPiloto("Piloto Cuatro", "piloto4@aerocontrol.com", claveCodificada);
        Usuario p5 = asegurarPiloto("Piloto Cinco", "piloto5@aerocontrol.com", claveCodificada);
        crearLicencia(p4, TipoLicencia.MEDICA, "MED-4001", hoy.minusMonths(11), hoy.plusDays(15), gestor);
        crearLicencia(p4, TipoLicencia.TECNICA, "TEC-4001", hoy.minusYears(1), hoy.plusYears(1), gestor);
        crearHoras(p4, hoy.minusDays(4), 18);
        crearHoras(p4, hoy.minusDays(12), 22);
        crearHoras(p4, hoy.minusDays(40), 30);
        crearLicencia(p5, TipoLicencia.MEDICA, "MED-5001", hoy.minusMonths(3), hoy.plusYears(1), gestor);
        crearLicencia(p5, TipoLicencia.TECNICA, "TEC-5001", hoy.minusMonths(3), hoy.plusYears(3), gestor);
        crearHoras(p5, hoy.minusDays(2), 25);
        crearHoras(p5, hoy.minusDays(9), 30);
        crearHoras(p5, hoy.minusDays(20), 28);
        crearHoras(p5, hoy.minusDays(75), 60);

        // Clima por aeropuerto (sin vuelo asociado), con temperatura
        Object[][] clima = {
            {"BGA", "Parcialmente nublado", 26.5, 14.0, 10.0, 12},
            {"BOG", "Nublado", 14.0, 22.0, 8.0, 25},
            {"MDE", "Lluvia ligera", 19.0, 18.0, 6.0, 40},
            {"CLO", "Despejado", 29.0, 10.0, 12.0, 8},
            {"CTG", "Tormenta electrica", 30.0, 58.0, 3.0, 5}
        };
        for (Object[] c : clima) {
            Aeropuerto a = aeropuertos.findByCodigo((String) c[0]).orElse(null);
            if (a == null) {
                continue;
            }
            double vis = (Double) c[4];
            double viento = (Double) c[3];
            ReporteClima r = new ReporteClima();
            r.setAeropuerto(a);
            r.setCondicion((String) c[1]);
            r.setTemperaturaC((Double) c[2]);
            r.setVientoKmh(viento);
            r.setVisibilidadKm(vis);
            r.setApto(vis >= 5 && viento <= 50);
            r.setObservaciones("Reporte de demostracion");
            r.setRegistradoPor(despachador);
            r.setFechaReporte(LocalDateTime.now().minusMinutes((Integer) c[5]));
            reportes.save(r);
        }
    }

    /**
     * Escenarios de demostracion (solo se ejecuta si no hay licencias):
     * - piloto@  : licencias vigentes y 20 h recientes  -> se puede asignar
     * - piloto2@ : licencias vigentes y 98 h recientes  -> rechazado en vuelos que lo pasen de 100 h/28 dias
     * - piloto3@ : licencia MEDICA vencida              -> rechazado por licencia
     */
    private void sembrarLicenciasYHoras(String claveCodificada) {
        Usuario gestor = usuarios.findByEmail("licencias@aerocontrol.com").orElse(null);
        Usuario p1 = usuarios.findByEmail("piloto@aerocontrol.com").orElse(null);
        Usuario p2 = asegurarPiloto("Piloto Dos", "piloto2@aerocontrol.com", claveCodificada);
        Usuario p3 = asegurarPiloto("Piloto Tres", "piloto3@aerocontrol.com", claveCodificada);
        if (gestor == null) {
            return;
        }
        LocalDate hoy = LocalDate.now(ZoneOffset.UTC);

        if (p1 != null) {
            crearLicencia(p1, TipoLicencia.MEDICA, "MED-1001", hoy.minusMonths(6), hoy.plusYears(1), gestor);
            crearLicencia(p1, TipoLicencia.TECNICA, "TEC-1001", hoy.minusMonths(6), hoy.plusYears(2), gestor);
            crearHoras(p1, hoy.minusDays(10), 20);
        }
        crearLicencia(p2, TipoLicencia.MEDICA, "MED-2001", hoy.minusMonths(6), hoy.plusYears(1), gestor);
        crearLicencia(p2, TipoLicencia.TECNICA, "TEC-2001", hoy.minusMonths(6), hoy.plusYears(2), gestor);
        crearHoras(p2, hoy.minusDays(5), 98);

        crearLicencia(p3, TipoLicencia.MEDICA, "MED-3001", hoy.minusYears(2), hoy.minusDays(10), gestor);
        crearLicencia(p3, TipoLicencia.TECNICA, "TEC-3001", hoy.minusMonths(6), hoy.plusYears(2), gestor);
        crearHoras(p3, hoy.minusDays(15), 10);
    }

    /** Vuelos de demostracion repartidos en el tiempo (solo con la semilla demo habilitada y sin vuelos). */
    private void sembrarVuelosDemo() {
        Usuario planificador = usuarios.findByEmail("planificador@aerocontrol.com").orElse(null);
        if (planificador == null) {
            return;
        }
        LocalDateTime ahora = LocalDateTime.now(ZoneOffset.UTC).withSecond(0).withNano(0);
        crearVuelo("AC101", "BGA", "BOG", ahora.minusMinutes(35), ahora.plusMinutes(40), EstadoVuelo.APROBADO, planificador);
        crearVuelo("AC102", "BOG", "CLO", ahora.minusHours(3), ahora.minusHours(2), EstadoVuelo.APROBADO, planificador);
        crearVuelo("AC210", "BOG", "MDE", ahora.plusHours(2), ahora.plusHours(3), EstadoVuelo.APROBADO, planificador);
        crearVuelo("AC305", "MDE", "CTG", ahora.plusHours(5), ahora.plusMinutes(380), EstadoVuelo.EN_VALIDACION, planificador);
        crearVuelo("AC410", "CTG", "BGA", ahora.plusHours(26), ahora.plusMinutes(1600), EstadoVuelo.PROGRAMADO, planificador);
        crearVuelo("AC512", "CLO", "BOG", ahora.plusHours(30), ahora.plusMinutes(1860), EstadoVuelo.BLOQUEADO_CLIMA, planificador);
    }

    private void crearVuelo(String codigo, String origen, String destino, LocalDateTime salida,
                            LocalDateTime llegada, EstadoVuelo estado, Usuario creador) {
        Aeropuerto o = aeropuertos.findByCodigo(origen).orElse(null);
        Aeropuerto d = aeropuertos.findByCodigo(destino).orElse(null);
        if (o == null || d == null) {
            return;
        }
        Vuelo v = new Vuelo();
        v.setCodigo(codigo);
        v.setOrigen(o);
        v.setDestino(d);
        v.setSalidaUtc(salida);
        v.setLlegadaUtc(llegada);
        v.setEstado(estado);
        v.setCreadoPor(creador);
        vuelos.save(v);
    }

    private Usuario asegurarPiloto(String nombre, String email, String claveCodificada) {
        return usuarios.findByEmail(email).orElseGet(() -> {
            Usuario u = new Usuario();
            u.setNombre(nombre);
            u.setEmail(email);
            u.setPassword(claveCodificada);
            u.setRol(Rol.PILOTO);
            return usuarios.save(u);
        });
    }

    private void crearLicencia(Usuario t, TipoLicencia tipo, String numero, LocalDate emision,
                               LocalDate vencimiento, Usuario validador) {
        Licencia l = new Licencia();
        l.setTripulante(t);
        l.setTipo(tipo);
        l.setNumero(numero);
        l.setFechaEmision(emision);
        l.setFechaVencimiento(vencimiento);
        l.setValidada(true);
        l.setValidadaPor(validador);
        licencias.save(l);
    }

    private void crearHoras(Usuario t, LocalDate fecha, double h) {
        HoraVuelo hv = new HoraVuelo();
        hv.setTripulante(t);
        hv.setFecha(fecha);
        hv.setHoras(h);
        horas.save(hv);
    }

    private void crearUsuario(String nombre, String email, String clave, Rol rol) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setEmail(email);
        u.setPassword(clave);
        u.setRol(rol);
        usuarios.save(u);
    }

    private Aeropuerto crearAeropuerto(String codigo, String nombre, String ciudad, String pais) {
        Aeropuerto a = new Aeropuerto();
        a.setCodigo(codigo);
        a.setNombre(nombre);
        a.setCiudad(ciudad);
        a.setPais(pais);
        a.setZonaHoraria("America/Bogota");
        return a;
    }
}