package co.edu.uts.aerocontrol.controller;

import java.util.function.Supplier;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import co.edu.uts.aerocontrol.dto.AsignacionForm;
import co.edu.uts.aerocontrol.dto.RequerimientoForm;
import co.edu.uts.aerocontrol.dto.VueloForm;
import co.edu.uts.aerocontrol.exception.ReglaNegocioException;
import co.edu.uts.aerocontrol.model.enums.Cargo;
import co.edu.uts.aerocontrol.security.UsuarioSesion;
import co.edu.uts.aerocontrol.service.DespachoService;
import co.edu.uts.aerocontrol.service.TripulacionService;
import co.edu.uts.aerocontrol.service.VueloService;
import jakarta.validation.Valid;

// HU-03 y HU-04: vuelos, requerimientos y tripulacion (solo PLANIFICADOR_RUTAS, lo exige AuthInterceptor)
@Controller
@RequestMapping("/planificador")
public class PlanificadorController {

    private final VueloService vueloService;
    private final TripulacionService tripulacionService;
    private final DespachoService despachoService;

    public PlanificadorController(VueloService vueloService, TripulacionService tripulacionService,
                                  DespachoService despachoService) {
        this.vueloService = vueloService;
        this.tripulacionService = tripulacionService;
        this.despachoService = despachoService;
    }

    @GetMapping
    public String inicio() {
        return "redirect:/planificador/vuelos";
    }

    @GetMapping("/vuelos")
    public String listar(Model model) {
        model.addAttribute("vuelos", vueloService.listar());
        return "planificador-vuelos";
    }

    @GetMapping("/vuelos/nuevo")
    public String nuevo(Model model) {
        if (!model.containsAttribute("vueloForm")) {
            model.addAttribute("vueloForm", new VueloForm());
        }
        prepararFormulario(model, null);
        return "planificador-vuelo-form";
    }

    @PostMapping("/vuelos")
    public String crear(@Valid @ModelAttribute("vueloForm") VueloForm form,
                        BindingResult br,
                        @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                        Model model,
                        RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                vueloService.crear(form, actor.getId());
                ra.addFlashAttribute("ok", "Vuelo creado en estado PROGRAMADO.");
                return "redirect:/planificador/vuelos";
            } catch (ReglaNegocioException e) {
                registrarError(br, e);
            }
        }
        prepararFormulario(model, null);
        return "planificador-vuelo-form";
    }

    @GetMapping("/vuelos/{id}/editar")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes ra) {
        try {
            if (!model.containsAttribute("vueloForm")) {
                model.addAttribute("vueloForm", vueloService.formularioDe(id));
            }
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/planificador/vuelos";
        }
        prepararFormulario(model, id);
        return "planificador-vuelo-form";
    }

    @PostMapping("/vuelos/{id}/editar")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("vueloForm") VueloForm form,
                             BindingResult br,
                             @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                             Model model,
                             RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                vueloService.actualizar(id, form, actor.getId());
                ra.addFlashAttribute("ok", "Vuelo actualizado.");
                return "redirect:/planificador/vuelos";
            } catch (ReglaNegocioException e) {
                if (e.getCampo() == null) {
                    // vuelo inexistente o no editable: volver al listado
                    ra.addFlashAttribute("error", e.getMessage());
                    return "redirect:/planificador/vuelos";
                }
                registrarError(br, e);
            }
        }
        prepararFormulario(model, id);
        return "planificador-vuelo-form";
    }

    @PostMapping("/vuelos/{id}/cancelar")
    public String cancelar(@PathVariable Long id,
                           @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                           RedirectAttributes ra) {
        try {
            vueloService.cancelar(id, actor.getId());
            ra.addFlashAttribute("ok", "Vuelo cancelado.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/planificador/vuelos";
    }

    @PostMapping("/vuelos/{id}/eliminar")
    public String eliminar(@PathVariable Long id,
                           @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                           RedirectAttributes ra) {
        try {
            vueloService.eliminar(id, actor.getId());
            ra.addFlashAttribute("ok", "Vuelo eliminado.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/planificador/vuelos";
    }

    // ---------- HU-04: requerimientos y tripulacion de un vuelo ----------

    @GetMapping("/vuelos/{id}")
    public String detalle(@PathVariable Long id, Model model, RedirectAttributes ra) {
        try {
            model.addAttribute("vuelo", vueloService.obtenerVista(id));
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/planificador/vuelos";
        }
        model.addAttribute("requerimientos", tripulacionService.requerimientos(id));
        model.addAttribute("asignaciones", tripulacionService.asignaciones(id));
        model.addAttribute("pilotos", tripulacionService.pilotosActivos());
        model.addAttribute("cargos", Cargo.values());
        model.addAttribute("faltantes", tripulacionService.faltantes(id));
        model.addAttribute("checkin", despachoService.checkinDe(id).orElse(null));
        return "planificador-vuelo-detalle";
    }

    /** Siguiente paso tras completar la tripulacion: pasar el vuelo a validacion del despachador. */
    @PostMapping("/vuelos/{id}/validacion")
    public String enviarAValidacion(@PathVariable Long id,
                                    @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                                    RedirectAttributes ra) {
        return procesar(id, null, ra, () -> {
            vueloService.enviarAValidacion(id, actor.getId());
            return "Vuelo enviado a validación. El despachador fue notificado.";
        });
    }

    @PostMapping("/vuelos/{id}/requerimientos")
    public String agregarRequerimiento(@PathVariable Long id,
                                       @Valid @ModelAttribute("requerimientoForm") RequerimientoForm form,
                                       BindingResult br,
                                       @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                                       RedirectAttributes ra) {
        return procesar(id, br, ra, () -> {
            tripulacionService.agregarRequerimiento(id, form, actor.getId());
            return "Requerimiento agregado.";
        });
    }

    @PostMapping("/vuelos/{id}/requerimientos/{reqId}/eliminar")
    public String eliminarRequerimiento(@PathVariable Long id, @PathVariable Long reqId,
                                        @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                                        RedirectAttributes ra) {
        return procesar(id, null, ra, () -> {
            tripulacionService.eliminarRequerimiento(id, reqId, actor.getId());
            return "Requerimiento eliminado.";
        });
    }

    @PostMapping("/vuelos/{id}/asignaciones")
    public String asignar(@PathVariable Long id,
                          @Valid @ModelAttribute("asignacionForm") AsignacionForm form,
                          BindingResult br,
                          @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                          RedirectAttributes ra) {
        return procesar(id, br, ra, () -> {
            tripulacionService.asignar(id, form, actor.getId());
            return "Tripulante asignado y notificado.";
        });
    }

    @PostMapping("/vuelos/{id}/asignaciones/{asigId}/quitar")
    public String quitar(@PathVariable Long id, @PathVariable Long asigId,
                         @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                         RedirectAttributes ra) {
        return procesar(id, null, ra, () -> {
            tripulacionService.quitarAsignacion(id, asigId, actor.getId());
            return "Tripulante retirado del vuelo.";
        });
    }

    /** Ejecuta la accion y deja el resultado como mensaje flash en la pagina de detalle del vuelo. */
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
        return "redirect:/planificador/vuelos/" + vueloId;
    }

    private void prepararFormulario(Model model, Long vueloId) {
        model.addAttribute("aeropuertos", vueloService.listarAeropuertos());
        model.addAttribute("vueloId", vueloId);
    }

    private void registrarError(BindingResult br, ReglaNegocioException e) {
        if (e.getCampo() != null) {
            br.rejectValue(e.getCampo(), "regla", e.getMessage());
        } else {
            br.reject("regla", e.getMessage());
        }
    }
}