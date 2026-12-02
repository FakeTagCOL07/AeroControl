package co.edu.uts.aerocontrol.controller;

import java.util.function.Supplier;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import co.edu.uts.aerocontrol.dto.HorasForm;
import co.edu.uts.aerocontrol.dto.LicenciaForm;
import co.edu.uts.aerocontrol.exception.ReglaNegocioException;
import co.edu.uts.aerocontrol.model.enums.TipoLicencia;
import co.edu.uts.aerocontrol.security.UsuarioSesion;
import co.edu.uts.aerocontrol.service.CumplimientoService;
import co.edu.uts.aerocontrol.service.LicenciaService;
import jakarta.validation.Valid;

// HU-05 y HU-06: licencias y horas acumuladas (solo GESTOR_LICENCIAS, lo exige AuthInterceptor)
@Controller
@RequestMapping("/licencias")
public class LicenciasController {

    private final LicenciaService licenciaService;
    private final CumplimientoService cumplimiento;

    public LicenciasController(LicenciaService licenciaService, CumplimientoService cumplimiento) {
        this.licenciaService = licenciaService;
        this.cumplimiento = cumplimiento;
    }

    @GetMapping
    public String inicio() {
        return "redirect:/licencias/tripulantes";
    }

    @GetMapping("/tripulantes")
    public String listar(Model model) {
        model.addAttribute("resumenes", licenciaService.resumen());
        model.addAttribute("limite28", cumplimiento.getLimite28());
        model.addAttribute("limite365", cumplimiento.getLimite365());
        return "licencias-tripulantes";
    }

    @GetMapping("/tripulantes/{id}")
    public String detalle(@PathVariable Long id, Model model, RedirectAttributes ra) {
        try {
            model.addAttribute("tripulante", licenciaService.tripulante(id));
            model.addAttribute("resumen", licenciaService.resumen(id));
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/licencias/tripulantes";
        }
        model.addAttribute("licencias", licenciaService.licencias(id));
        model.addAttribute("horas", licenciaService.horas(id));
        model.addAttribute("tipos", TipoLicencia.values());
        return "licencias-detalle";
    }

    @PostMapping("/tripulantes/{id}/licencias")
    public String registrarLicencia(@PathVariable Long id,
                                    @Valid @ModelAttribute("licenciaForm") LicenciaForm form,
                                    BindingResult br,
                                    @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                                    RedirectAttributes ra) {
        return procesar(id, br, ra, () -> {
            licenciaService.registrarLicencia(id, form, actor.getId());
            return "Licencia registrada. Queda pendiente de validación.";
        });
    }

    @PostMapping("/tripulantes/{id}/licencias/{licId}/validar")
    public String validar(@PathVariable Long id, @PathVariable Long licId,
                          @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                          RedirectAttributes ra) {
        return procesar(id, null, ra, () -> {
            licenciaService.validar(id, licId, actor.getId());
            return "Licencia validada.";
        });
    }

    @PostMapping("/tripulantes/{id}/licencias/{licId}/revocar")
    public String revocar(@PathVariable Long id, @PathVariable Long licId,
                          @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                          RedirectAttributes ra) {
        return procesar(id, null, ra, () -> {
            licenciaService.revocar(id, licId, actor.getId());
            return "Validación revocada.";
        });
    }

    @PostMapping("/tripulantes/{id}/licencias/{licId}/eliminar")
    public String eliminar(@PathVariable Long id, @PathVariable Long licId,
                           @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                           RedirectAttributes ra) {
        return procesar(id, null, ra, () -> {
            licenciaService.eliminar(id, licId, actor.getId());
            return "Licencia eliminada.";
        });
    }

    @PostMapping("/tripulantes/{id}/horas")
    public String registrarHoras(@PathVariable Long id,
                                 @Valid @ModelAttribute("horasForm") HorasForm form,
                                 BindingResult br,
                                 @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                                 RedirectAttributes ra) {
        return procesar(id, br, ra, () -> {
            boolean excede = licenciaService.registrarHoras(id, form, actor.getId());
            return excede
                    ? "Horas registradas. Atención: el tripulante supera un límite legal de horas y no podrá ser asignado."
                    : "Horas registradas.";
        });
    }

    /** Ejecuta la accion y deja el resultado como mensaje flash en la ficha del tripulante. */
    private String procesar(Long tripulanteId, BindingResult br, RedirectAttributes ra, Supplier<String> accion) {
        if (br != null && br.hasErrors()) {
            ra.addFlashAttribute("error", br.getAllErrors().get(0).getDefaultMessage());
        } else {
            try {
                ra.addFlashAttribute("ok", accion.get());
            } catch (ReglaNegocioException e) {
                ra.addFlashAttribute("error", e.getMessage());
            }
        }
        return "redirect:/licencias/tripulantes/" + tripulanteId;
    }
}
