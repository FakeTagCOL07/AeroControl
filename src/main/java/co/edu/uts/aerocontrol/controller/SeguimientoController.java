package co.edu.uts.aerocontrol.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.SessionAttribute;

import co.edu.uts.aerocontrol.dto.SeguimientoVuelo;
import co.edu.uts.aerocontrol.service.SeguimientoService;
import co.edu.uts.aerocontrol.security.UsuarioSesion;
import co.edu.uts.aerocontrol.model.enums.Rol;
import co.edu.uts.aerocontrol.repository.AsignacionTripulacionRepository;

/** Seguimiento de la ejecucion y ubicacion de los vuelos (visible para todos los roles). */
@Controller
public class SeguimientoController {

    private final SeguimientoService seguimiento;
    private final AsignacionTripulacionRepository asignaciones;

    public SeguimientoController(SeguimientoService seguimiento, AsignacionTripulacionRepository asignaciones) {
        this.seguimiento = seguimiento;
        this.asignaciones = asignaciones;
    }

    @GetMapping("/seguimiento")
    public String seguimiento(@SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion sesion, Model model) {
        List<SeguimientoVuelo> lista = seguimiento.listar();
        if (sesion.getRol() == Rol.PILOTO) {
            var idsPropios = asignaciones.findByTripulanteId(sesion.getId()).stream()
                    .map(a -> a.getVuelo().getId()).collect(java.util.stream.Collectors.toSet());
            lista = lista.stream().filter(v -> idsPropios.contains(v.getId())).toList();
        }
        model.addAttribute("vuelos", lista);
        model.addAttribute("salidas", lista.stream()
                .sorted(java.util.Comparator.comparing(SeguimientoVuelo::getSalidaUtc)).toList());
        model.addAttribute("llegadas", lista.stream()
                .sorted(java.util.Comparator.comparing(SeguimientoVuelo::getLlegadaUtc)).toList());
        model.addAttribute("etapas", List.of("Programado", "Validación", "Aprobado", "En vuelo", "Aterrizado"));
        model.addAttribute("totalVuelos", lista.size());
        model.addAttribute("enVuelo", lista.stream().filter(SeguimientoVuelo::isEnVuelo).count());
        model.addAttribute("porDespegar", lista.stream()
                .filter(v -> v.getEtapa() >= 1 && v.getEtapa() <= 3 && !v.isRetenido()).count());
        model.addAttribute("retenidos", lista.stream().filter(SeguimientoVuelo::isRetenido).count());
        model.addAttribute("aterrizados", lista.stream().filter(SeguimientoVuelo::isFinalizado).count());
        return "seguimiento";
    }
}
