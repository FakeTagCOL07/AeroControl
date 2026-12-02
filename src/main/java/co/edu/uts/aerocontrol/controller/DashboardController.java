package co.edu.uts.aerocontrol.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.SessionAttribute;

import co.edu.uts.aerocontrol.dto.ResumenTripulante;
import co.edu.uts.aerocontrol.dto.TarjetaResumen;
import co.edu.uts.aerocontrol.model.enums.EstadoLicencia;
import co.edu.uts.aerocontrol.model.enums.EstadoVuelo;
import co.edu.uts.aerocontrol.model.enums.Rol;
import co.edu.uts.aerocontrol.repository.VueloRepository;
import co.edu.uts.aerocontrol.security.UsuarioSesion;
import co.edu.uts.aerocontrol.service.AuditoriaService;
import co.edu.uts.aerocontrol.service.LicenciaService;
import co.edu.uts.aerocontrol.service.NotificacionService;
import co.edu.uts.aerocontrol.service.PilotoService;
import co.edu.uts.aerocontrol.service.UsuarioService;

/**
 * Panel principal personalizado por rol. Las gráficas se cargan por JavaScript desde /api/estadisticas/resumen
 * (Chart.js), de modo que se actualizan sin recargar la página y respetan el filtro día / semana / mes.
 */
@Controller
public class DashboardController {

    private final UsuarioService usuarioService;
    private final AuditoriaService auditoria;
    private final VueloRepository vuelos;
    private final LicenciaService licenciaService;
    private final PilotoService pilotoService;
    private final NotificacionService notificaciones;

    public DashboardController(UsuarioService usuarioService, AuditoriaService auditoria, VueloRepository vuelos,
                               LicenciaService licenciaService, PilotoService pilotoService,
                               NotificacionService notificaciones) {
        this.usuarioService = usuarioService;
        this.auditoria = auditoria;
        this.vuelos = vuelos;
        this.licenciaService = licenciaService;
        this.pilotoService = pilotoService;
        this.notificaciones = notificaciones;
    }

    @GetMapping("/dashboard")
    public String dashboard(@SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion sesion, Model model) {
        Rol rol = sesion.getRol();
        List<TarjetaResumen> tarjetas = new ArrayList<>();

        switch (rol) {
            case ADMINISTRADOR -> {
                long total = usuarioService.contar();
                long activos = usuarioService.contarActivos();
                long pendientes = usuarioService.contarPendientes();
                tarjetas.add(new TarjetaResumen("Usuarios registrados", String.valueOf(total), "people", "primary"));
                tarjetas.add(new TarjetaResumen("Cuentas activas", String.valueOf(activos), "person-check", "success"));
                tarjetas.add(new TarjetaResumen("Solicitudes pendientes", String.valueOf(pendientes), "person-exclamation", "warning"));
                tarjetas.add(new TarjetaResumen("Vuelos registrados", String.valueOf(vuelos.count()), "airplane", "info"));
                model.addAttribute("pendientes", usuarioService.listarPendientes().stream().limit(5).toList());
                model.addAttribute("ultimosEventos", auditoria.ultimos(8));
                model.addAttribute("accesoUrl", "/admin/usuarios");
                model.addAttribute("accesoTexto", "Gestionar usuarios y roles");
            }
            case PLANIFICADOR_RUTAS -> {
                tarjetas.add(tarjetaVuelos("Programados", EstadoVuelo.PROGRAMADO, "calendar2-week", "primary"));
                tarjetas.add(tarjetaVuelos("En validación", EstadoVuelo.EN_VALIDACION, "hourglass-split", "warning"));
                tarjetas.add(tarjetaVuelos("Retenidos por clima", EstadoVuelo.BLOQUEADO_CLIMA, "cloud-lightning-rain", "danger"));
                tarjetas.add(tarjetaVuelos("Aprobados", EstadoVuelo.APROBADO, "check-circle", "success"));
                model.addAttribute("tripulacion", licenciaService.resumen());
                model.addAttribute("accesoUrl", "/planificador/vuelos");
                model.addAttribute("accesoTexto", "Ir a itinerarios");
            }
            case DESPACHADOR -> {
                tarjetas.add(tarjetaVuelos("Por validar", EstadoVuelo.EN_VALIDACION, "hourglass-split", "warning"));
                tarjetas.add(tarjetaVuelos("Retenidos por clima", EstadoVuelo.BLOQUEADO_CLIMA, "cloud-lightning-rain", "danger"));
                tarjetas.add(tarjetaVuelos("Aprobados", EstadoVuelo.APROBADO, "check-circle", "success"));
                model.addAttribute("porValidar", vuelos.findByEstadoInOrderBySalidaUtcAsc(
                        List.of(EstadoVuelo.EN_VALIDACION, EstadoVuelo.BLOQUEADO_CLIMA)));
                model.addAttribute("accesoUrl", "/despacho/vuelos");
                model.addAttribute("accesoTexto", "Ir a clima y check-in");
            }
            case GESTOR_LICENCIAS -> {
                List<ResumenTripulante> r = licenciaService.resumen();
                long noAptos = r.stream().filter(x -> !x.isApto()).count();
                long porVencer = r.stream().filter(x -> x.getMedica() == EstadoLicencia.POR_VENCER
                        || x.getTecnica() == EstadoLicencia.POR_VENCER).count();
                tarjetas.add(new TarjetaResumen("Tripulantes activos", String.valueOf(r.size()), "people", "primary"));
                tarjetas.add(new TarjetaResumen("Licencias por vencer", String.valueOf(porVencer), "exclamation-triangle", "warning"));
                tarjetas.add(new TarjetaResumen("No aptos para volar", String.valueOf(noAptos), "x-octagon", "danger"));
                model.addAttribute("semaforo", r);
                model.addAttribute("accesoUrl", "/licencias/tripulantes");
                model.addAttribute("accesoTexto", "Ir a licencias y horas");
            }
            case PILOTO -> {
                var proximos = pilotoService.proximos(sesion.getId());
                var realizados = pilotoService.realizados(sesion.getId());
                tarjetas.add(new TarjetaResumen("Vuelos confirmados",
                        String.valueOf(pilotoService.confirmados(sesion.getId()).size()), "check-circle", "success"));
                tarjetas.add(new TarjetaResumen("Pendientes de aprobación",
                        String.valueOf(pilotoService.pendientes(sesion.getId()).size()), "hourglass-split", "warning"));
                tarjetas.add(new TarjetaResumen("Vuelos realizados",
                        String.valueOf(realizados.size()), "flag", "info"));
                tarjetas.add(new TarjetaResumen("Notificaciones sin leer",
                        String.valueOf(notificaciones.noLeidas(sesion.getId())), "bell", "primary"));
                model.addAttribute("proximos", proximos.stream().limit(4).toList());
                model.addAttribute("historial", realizados.stream()
                        .sorted((a, b) -> b.getVuelo().getSalidaUtc().compareTo(a.getVuelo().getSalidaUtc()))
                        .limit(5).toList());
                model.addAttribute("miResumen", licenciaService.resumen(sesion.getId()));
                model.addAttribute("ultimasNotificaciones", notificaciones.listar(sesion.getId()).stream().limit(4).toList());
                model.addAttribute("accesoUrl", "/piloto/itinerario");
                model.addAttribute("accesoTexto", "Ver mi itinerario");
            }
        }
        model.addAttribute("tarjetas", tarjetas);
        return "dashboard";
    }

    private TarjetaResumen tarjetaVuelos(String etiqueta, EstadoVuelo estado, String icono, String color) {
        return new TarjetaResumen(etiqueta, String.valueOf(vuelos.countByEstado(estado)), icono, color);
    }
}
