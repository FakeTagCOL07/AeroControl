package co.edu.uts.aerocontrol.controller;

import java.util.function.Supplier;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.WebRequest;

import co.edu.uts.aerocontrol.exception.SesionInvalidaException;
import co.edu.uts.aerocontrol.security.UsuarioSesion;
import co.edu.uts.aerocontrol.service.NotificacionService;

@ControllerAdvice
public class GlobalModelAdvice {

    private final NotificacionService notificaciones;

    public GlobalModelAdvice(NotificacionService notificaciones) {
        this.notificaciones = notificaciones;
    }

    @ModelAttribute("sesion")
    public UsuarioSesion sesion(WebRequest req) {
        return (UsuarioSesion) req.getAttribute(UsuarioSesion.ATRIBUTO, RequestAttributes.SCOPE_SESSION);
    }

    @ModelAttribute("rutaActual")
    public String rutaActual(WebRequest req) {
        return req.getDescription(false).substring("uri=".length());
    }

    /** Notificaciones sin leer del usuario (para el contador del menu). */
    @ModelAttribute("noLeidas")
    public Supplier<Long> noLeidas(WebRequest req) {
        UsuarioSesion s = sesion(req);
        // Perezoso: la consulta solo corre si la plantilla lo pide (no en redirecciones ni POST).
        return s == null ? () -> 0L : () -> notificaciones.noLeidas(s.getId());
    }

    /** Sin sesión válida: vuelve al login. */
    @ExceptionHandler(SesionInvalidaException.class)
    public String sesionInvalida(SesionInvalidaException ex) {
        return "redirect:" + ex.getDestino();
    }
}
