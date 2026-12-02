package co.edu.uts.aerocontrol.controller;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import co.edu.uts.aerocontrol.exception.ReglaNegocioException;
import co.edu.uts.aerocontrol.model.HoraVuelo;
import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.model.enums.Rol;
import co.edu.uts.aerocontrol.security.UsuarioSesion;
import co.edu.uts.aerocontrol.service.LicenciaService;
import co.edu.uts.aerocontrol.service.PilotoService;
import co.edu.uts.aerocontrol.service.UsuarioService;

/** Perfil profesional del tripulante y gestión de la contraseña propia. */
@Controller
public class PerfilController {

    /** Roles que pueden ver el perfil de otro tripulante. */
    private static final Set<Rol> VEN_OTROS = EnumSet.of(Rol.ADMINISTRADOR, Rol.GESTOR_LICENCIAS, Rol.PLANIFICADOR_RUTAS);

    private final UsuarioService usuarioService;
    private final LicenciaService licenciaService;
    private final PilotoService pilotoService;

    public PerfilController(UsuarioService usuarioService, LicenciaService licenciaService, PilotoService pilotoService) {
        this.usuarioService = usuarioService;
        this.licenciaService = licenciaService;
        this.pilotoService = pilotoService;
    }

    @GetMapping("/perfil")
    public String propio(@SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion sesion, Model model) {
        return cargar(sesion.getId(), sesion, model);
    }

    @GetMapping("/perfil/{id}")
    public String deOtro(@PathVariable Long id,
                         @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion sesion, Model model) {
        if (!id.equals(sesion.getId()) && !VEN_OTROS.contains(sesion.getRol())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return cargar(id, sesion, model);
    }

    @PostMapping("/perfil/password")
    public String cambiarPassword(@RequestParam String actual,
                                  @RequestParam String nueva,
                                  @RequestParam String confirmacion,
                                  @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion sesion,
                                  RedirectAttributes ra) {
        try {
            usuarioService.cambiarPassword(sesion.getId(), actual, nueva, confirmacion);
            ra.addFlashAttribute("ok", "Contraseña actualizada correctamente.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/perfil";
    }

    @PostMapping("/perfil/foto")
    public String foto(@RequestParam(required = false) String url,
                       @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion sesion,
                       RedirectAttributes ra) {
        try {
            usuarioService.actualizarFoto(sesion.getId(), url);
            ra.addFlashAttribute("ok", "Fotografía actualizada.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/perfil";
    }

    private String cargar(Long id, UsuarioSesion sesion, Model model) {
        Usuario u = usuarioService.buscar(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("u", u);
        model.addAttribute("propio", id.equals(sesion.getId()));
        if (u.getRol() == Rol.PILOTO) {
            List<HoraVuelo> horas = licenciaService.horas(id);
            model.addAttribute("resumen", licenciaService.resumen(id));
            model.addAttribute("licencias", licenciaService.licencias(id));
            model.addAttribute("horasRecientes", horas.stream().limit(6).toList());
            model.addAttribute("horasTotales", horas.stream().mapToDouble(HoraVuelo::getHoras).sum());
            model.addAttribute("cargo", pilotoService.cargoDe(id));
            model.addAttribute("realizados", pilotoService.realizados(id).size());
            model.addAttribute("proximos", pilotoService.proximos(id).stream().limit(4).toList());
        }
        return "perfil";
    }
}
