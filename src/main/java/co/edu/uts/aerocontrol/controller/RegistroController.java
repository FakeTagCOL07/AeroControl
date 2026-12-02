package co.edu.uts.aerocontrol.controller;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import co.edu.uts.aerocontrol.dto.RegistroForm;
import co.edu.uts.aerocontrol.exception.ReglaNegocioException;
import co.edu.uts.aerocontrol.model.enums.Rol;
import co.edu.uts.aerocontrol.service.CorreoService;
import co.edu.uts.aerocontrol.service.UsuarioService;
import jakarta.validation.Valid;

/** Rutas públicas: registro de cuentas (con aprobación) y recuperación de contraseña. */
@Controller
public class RegistroController {

    private final UsuarioService usuarioService;
    private final CorreoService correo;

    /** Modo demostración: si el correo no está configurado, muestra el enlace en pantalla. Desactivar en producción. */
    @Value("${aerocontrol.recuperacion.mostrar-enlace:true}")
    private boolean mostrarEnlace;

    public RegistroController(UsuarioService usuarioService, CorreoService correo) {
        this.usuarioService = usuarioService;
        this.correo = correo;
    }

    /** El administrador nunca se puede solicitar desde el registro público. */
    private static List<Rol> rolesPublicos() {
        return Arrays.stream(Rol.values()).filter(r -> r != Rol.ADMINISTRADOR).toList();
    }

    // ---------- Registro ----------

    @GetMapping("/registro")
    public String formulario(Model model) {
        if (!model.containsAttribute("registroForm")) {
            model.addAttribute("registroForm", new RegistroForm());
        }
        model.addAttribute("roles", rolesPublicos());
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("registroForm") RegistroForm form,
                            BindingResult br, Model model) {
        if (!br.hasErrors()) {
            try {
                usuarioService.registroPublico(form);
                return "redirect:/login?registrado";
            } catch (ReglaNegocioException e) {
                br.rejectValue(e.getCampo() != null ? e.getCampo() : "email", "regla", e.getMessage());
            } catch (DataIntegrityViolationException e) {
                br.rejectValue("email", "duplicado", "Ya existe una cuenta con ese correo o documento.");
            }
        }
        model.addAttribute("roles", rolesPublicos());
        return "registro";
    }

    // ---------- Recuperar contraseña ----------

    @GetMapping("/recuperar")
    public String recuperar() {
        return "recuperar";
    }

    @PostMapping("/recuperar")
    public String solicitar(@RequestParam String correo, Model model) {
        Optional<String> token = usuarioService.solicitarRecuperacion(correo);
        token.ifPresent(t -> {
            String enlace = ServletUriComponentsBuilder.fromCurrentContextPath()
                    .path("/restablecer").queryParam("token", t).build().toUriString();
            boolean enviado = this.correo.enviar(correo.trim().toLowerCase(),
                    "AeroControl: restablecer contraseña",
                    "Recibimos una solicitud para restablecer tu contraseña.\n\nUsa este enlace (válido 30 minutos):\n"
                            + enlace + "\n\nSi no fuiste tú, ignora este mensaje.");
            if (!enviado && mostrarEnlace) {
                model.addAttribute("enlaceDemo", enlace);
            }
        });
        // Misma respuesta exista o no la cuenta (no revela qué correos están registrados)
        model.addAttribute("enviado", true);
        return "recuperar";
    }

    @GetMapping("/restablecer")
    public String restablecer(@RequestParam(required = false) String token, Model model) {
        model.addAttribute("token", token);
        model.addAttribute("tokenValido", usuarioService.tokenValido(token));
        return "restablecer";
    }

    @PostMapping("/restablecer")
    public String guardar(@RequestParam String token,
                          @RequestParam String password,
                          @RequestParam String confirmacion,
                          Model model) {
        try {
            usuarioService.restablecer(token, password, confirmacion);
            return "redirect:/login?restablecido";
        } catch (ReglaNegocioException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("token", token);
            model.addAttribute("tokenValido", usuarioService.tokenValido(token));
            return "restablecer";
        }
    }
}
