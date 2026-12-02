package co.edu.uts.aerocontrol.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.SessionAttribute;

import co.edu.uts.aerocontrol.security.UsuarioSesion;
import co.edu.uts.aerocontrol.service.PilotoService;

// HU-10: itinerario personal (solo PILOTO, lo exige AuthInterceptor)
@Controller
public class PilotoController {

    private final PilotoService pilotoService;

    public PilotoController(PilotoService pilotoService) {
        this.pilotoService = pilotoService;
    }

    @GetMapping("/piloto")
    public String inicio() {
        return "redirect:/piloto/itinerario";
    }

    @GetMapping("/piloto/itinerario")
    public String itinerario(@SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion actor, Model model) {
        model.addAttribute("confirmados", pilotoService.confirmados(actor.getId()));
        model.addAttribute("pendientes", pilotoService.pendientes(actor.getId()));
        model.addAttribute("cancelados", pilotoService.cancelados(actor.getId()));
        return "piloto-itinerario";
    }
}
