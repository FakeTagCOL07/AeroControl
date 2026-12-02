package co.edu.uts.aerocontrol.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import co.edu.uts.aerocontrol.security.UsuarioSesion;
import co.edu.uts.aerocontrol.service.NotificacionService;

// Panel de notificaciones del usuario autenticado (cualquier rol): HU-09 / HU-10
@Controller
@RequestMapping("/notificaciones")
public class NotificacionesController {

    private final NotificacionService notificaciones;

    public NotificacionesController(NotificacionService notificaciones) {
        this.notificaciones = notificaciones;
    }

    @GetMapping
    public String listar(@SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor, Model model) {
        model.addAttribute("notificaciones", notificaciones.listar(actor.getId()));
        return "notificaciones";
    }

    @PostMapping("/{id}/leer")
    public String leer(@PathVariable Long id, @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor) {
        notificaciones.marcarLeida(id, actor.getId());
        return "redirect:/notificaciones";
    }

    @PostMapping("/leer-todas")
    public String leerTodas(@SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor) {
        notificaciones.marcarTodasLeidas(actor.getId());
        return "redirect:/notificaciones";
    }
}
