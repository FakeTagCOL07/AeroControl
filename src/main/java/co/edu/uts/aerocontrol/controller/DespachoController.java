package co.edu.uts.aerocontrol.controller;

import java.util.function.Supplier;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import co.edu.uts.aerocontrol.dto.CheckinForm;
import co.edu.uts.aerocontrol.dto.ClimaForm;
import co.edu.uts.aerocontrol.exception.ReglaNegocioException;
import co.edu.uts.aerocontrol.security.UsuarioSesion;
import co.edu.uts.aerocontrol.service.ClimaService;
import co.edu.uts.aerocontrol.service.DespachoService;
import co.edu.uts.aerocontrol.service.TripulacionService;
import jakarta.validation.Valid;

// HU-07 y HU-08: clima y check-in operativo (solo DESPACHADOR, lo exige AuthInterceptor)
@Controller
@RequestMapping("/despacho")
public class DespachoController {

    private final DespachoService despachoService;
    private final ClimaService climaService;
    private final TripulacionService tripulacionService;

    public DespachoController(DespachoService despachoService, ClimaService climaService,
                              TripulacionService tripulacionService) {
        this.despachoService = despachoService;
        this.climaService = climaService;
        this.tripulacionService = tripulacionService;
    }

    @GetMapping
    public String inicio() {
        return "redirect:/despacho/vuelos";
    }

    @GetMapping("/vuelos")
    public String listar(Model model) {
        model.addAttribute("vuelos", despachoService.vuelosParaDespacho());
        return "despacho-vuelos";
    }

    @GetMapping("/vuelos/{id}")
    public String detalle(@PathVariable Long id, Model model, RedirectAttributes ra) {
        try {
            model.addAttribute("vuelo", despachoService.vista(id));
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/despacho/vuelos";
        }
        var cumplimientos = despachoService.cumplimientoTripulacion(id);
        var requerimientos = tripulacionService.requerimientos(id);
        var reportes = climaService.reportesDe(id);
        model.addAttribute("tripulacion", cumplimientos);
        model.addAttribute("requerimientos", requerimientos);
        model.addAttribute("reportes", reportes);
        model.addAttribute("pendientes", despachoService.requisitosPendientes(id, requerimientos, cumplimientos, reportes));
        model.addAttribute("checkin", despachoService.checkinDe(id).orElse(null));
        model.addAttribute("visibilidadMinima", climaService.getVisibilidadMinimaKm());
        model.addAttribute("vientoMaximo", climaService.getVientoMaximoKmh());
        return "despacho-vuelo-detalle";
    }

    @PostMapping("/vuelos/{id}/clima")
    public String registrarClima(@PathVariable Long id,
                                 @Valid @ModelAttribute("climaForm") ClimaForm form,
                                 BindingResult br,
                                 @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                                 RedirectAttributes ra) {
        return procesar(id, br, ra, () -> {
            boolean apto = climaService.registrar(id, form, actor.getId()).isApto();
            return apto ? "Reporte registrado: clima APTO."
                        : "Reporte registrado: clima NO APTO. El vuelo quedó bloqueado por clima.";
        });
    }

    @PostMapping("/vuelos/{id}/aprobar")
    public String aprobar(@PathVariable Long id,
                          @Valid @ModelAttribute("checkinForm") CheckinForm form,
                          BindingResult br,
                          @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                          RedirectAttributes ra) {
        return procesar(id, br, ra, () -> {
            despachoService.aprobar(id, form, actor.getId());
            return "Check-in aprobado. El vuelo quedó APROBADO y la tripulación fue notificada.";
        });
    }

    @PostMapping("/vuelos/{id}/rechazar")
    public String rechazar(@PathVariable Long id,
                           @Valid @ModelAttribute("checkinForm") CheckinForm form,
                           BindingResult br,
                           @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                           RedirectAttributes ra) {
        return procesar(id, br, ra, () -> {
            despachoService.rechazar(id, form, actor.getId());
            return "Check-in rechazado. El vuelo regresó a PROGRAMADO y se avisó al planificador.";
        });
    }

    private String procesar(Long vueloId, BindingResult br, RedirectAttributes ra, Supplier<String> accion) {
        if (br != null && br.hasErrors()) {
            ra.addFlashAttribute("error", br.getAllErrors().get(0).getDefaultMessage());
        } else {
            try {
                ra.addFlashAttribute("ok", accion.get());
            } catch (ReglaNegocioException e) {
                ra.addFlashAttribute("error", e.getMessage());
            }
        }
        return "redirect:/despacho/vuelos/" + vueloId;
    }
}
