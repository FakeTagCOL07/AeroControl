package co.edu.uts.aerocontrol.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import co.edu.uts.aerocontrol.dto.UsuarioForm;
import co.edu.uts.aerocontrol.exception.ReglaNegocioException;
import co.edu.uts.aerocontrol.model.Auditoria;
import co.edu.uts.aerocontrol.model.enums.Rol;
import co.edu.uts.aerocontrol.security.UsuarioSesion;
import co.edu.uts.aerocontrol.service.AuditoriaService;
import co.edu.uts.aerocontrol.service.UsuarioService;
import jakarta.validation.Valid;

// HU-02: usuarios, roles y auditoría (solo ADMINISTRADOR, lo exige AuthInterceptor)
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UsuarioService usuarioService;
    private final AuditoriaService auditoria;

    public AdminController(UsuarioService usuarioService, AuditoriaService auditoria) {
        this.usuarioService = usuarioService;
        this.auditoria = auditoria;
    }

    @GetMapping("/usuarios")
    public String listar(Model model) {
        if (!model.containsAttribute("usuarioForm")) {
            model.addAttribute("usuarioForm", new UsuarioForm());
        }
        cargarListado(model);
        return "admin-usuarios";
    }

    @PostMapping("/usuarios")
    public String registrar(@Valid @ModelAttribute("usuarioForm") UsuarioForm form,
                            BindingResult br,
                            @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                            Model model,
                            RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                usuarioService.registrar(form, actor.getId());
                ra.addFlashAttribute("ok", "Usuario registrado correctamente.");
                return "redirect:/admin/usuarios";
            } catch (ReglaNegocioException e) {
                br.rejectValue(e.getCampo() != null ? e.getCampo() : "email", "regla", e.getMessage());
            } catch (IllegalArgumentException | DataIntegrityViolationException e) {
                br.rejectValue("email", "duplicado", "Ya existe un usuario con ese correo o documento.");
            }
        }
        cargarListado(model);
        return "admin-usuarios";
    }

    @PostMapping("/usuarios/{id}/rol")
    public String cambiarRol(@PathVariable Long id,
                             @RequestParam Rol rol,
                             @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                             RedirectAttributes ra) {
        try {
            usuarioService.cambiarRol(id, rol, actor.getId());
            ra.addFlashAttribute("ok", "Rol actualizado.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/estado")
    public String cambiarEstado(@PathVariable Long id,
                                @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                                RedirectAttributes ra) {
        try {
            boolean activo = usuarioService.cambiarEstado(id, actor.getId());
            ra.addFlashAttribute("ok", activo ? "Usuario activado." : "Usuario desactivado.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    // Registro público con aprobación administrativa
    @PostMapping("/usuarios/{id}/aprobar")
    public String aprobar(@PathVariable Long id,
                          @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                          RedirectAttributes ra) {
        try {
            usuarioService.aprobar(id, actor.getId());
            ra.addFlashAttribute("ok", "Cuenta aprobada y activada.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/rechazar")
    public String rechazar(@PathVariable Long id,
                           @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                           RedirectAttributes ra) {
        try {
            usuarioService.rechazar(id, actor.getId());
            ra.addFlashAttribute("ok", "Solicitud rechazada.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/datos")
    public String datos(@PathVariable Long id,
                        @RequestParam String nombre,
                        @RequestParam(required = false) String documento,
                        @RequestParam(required = false) String telefono,
                        @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor,
                        RedirectAttributes ra) {
        try {
            usuarioService.actualizarDatos(id, nombre, documento, telefono, actor.getId());
            ra.addFlashAttribute("ok", "Datos de la cuenta actualizados.");
        } catch (ReglaNegocioException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("error", e instanceof ReglaNegocioException ? e.getMessage()
                    : "Ese documento ya pertenece a otra cuenta.");
        }
        return "redirect:/admin/usuarios";
    }

    @GetMapping("/auditoria")
    public String auditoria(@RequestParam(defaultValue = "0") int page, Model model) {
        Page<Auditoria> pagina = auditoria.pagina(page, 20);
        model.addAttribute("pagina", pagina);
        return "admin-auditoria";
    }

    private void cargarListado(Model model) {
        model.addAttribute("usuarios", usuarioService.listarTodos());
        model.addAttribute("pendientes", usuarioService.listarPendientes());
        model.addAttribute("roles", Rol.values());
    }
}