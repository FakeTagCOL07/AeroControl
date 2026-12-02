package co.edu.uts.aerocontrol.controller;

import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.WebRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.security.UsuarioSesion;
import co.edu.uts.aerocontrol.service.AuditoriaService;
import co.edu.uts.aerocontrol.service.UsuarioService;

// HU-01: inicio y cierre de sesión
@Controller
public class AuthController {

    private final UsuarioService usuarioService;
    private final AuditoriaService auditoria;

    public AuthController(UsuarioService usuarioService, AuditoriaService auditoria) {
        this.usuarioService = usuarioService;
        this.auditoria = auditoria;
    }

    @GetMapping("/login")
    public String mostrarLogin(WebRequest request) {
        return request.getAttribute(UsuarioSesion.ATRIBUTO, RequestAttributes.SCOPE_SESSION) != null ? "redirect:/dashboard" : "login";
    }

    @PostMapping("/login")
    public String procesarLogin(@RequestParam String correo,
                                @RequestParam String password,
                                HttpServletRequest request,
                                Model model) {
        Optional<Usuario> usuario = usuarioService.autenticar(correo, password);

        if (usuario.isEmpty()) {
            auditoria.registrar(null, "LOGIN_FALLIDO", "Usuario", "Intento con correo: " + correo);
            Optional<Usuario> real = usuarioService.credencialesCorrectas(correo, password);
            if (real.isPresent() && real.get().isPendiente()) {
                model.addAttribute("aviso", "Tu cuenta está pendiente de aprobación. Un administrador la revisará pronto.");
            } else if (real.isPresent()) {
                model.addAttribute("error", "Tu cuenta está desactivada. Comunícate con el administrador.");
            } else {
                model.addAttribute("error", "Credenciales inválidas. Verifica tu correo y contraseña.");
            }
            model.addAttribute("correo", correo);
            return "login";
        }

        // Rotar el identificador de sesión al autenticar para mitigar session fixation.
        HttpSession anterior = request.getSession(false);
        if (anterior != null) {
            anterior.invalidate();
        }
        HttpSession nueva = request.getSession(true);
        nueva.setAttribute(UsuarioSesion.ATRIBUTO, new UsuarioSesion(usuario.get()));
        auditoria.registrar(usuario.get().getId(), "LOGIN", "Usuario", "Inicio de sesión");
        return "redirect:/dashboard";
    }

    @PostMapping("/logout")
    public String cerrarSesion(HttpServletRequest request) {
        HttpSession actual = request.getSession(false);
        if (actual != null) {
            Object usuario = actual.getAttribute(UsuarioSesion.ATRIBUTO);
            if (usuario instanceof UsuarioSesion u) {
                auditoria.registrar(u.getId(), "LOGOUT", "Usuario", "Cierre de sesión");
            }
            actual.invalidate();
        }
        return "redirect:/login?logout";
    }
}