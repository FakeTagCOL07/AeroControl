package co.edu.uts.aerocontrol.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.EnumSet;
import java.util.Set;
import co.edu.uts.aerocontrol.model.enums.Rol;

import co.edu.uts.aerocontrol.security.UsuarioSesion;
import co.edu.uts.aerocontrol.service.EstadisticasService;

/** JSON para Chart.js, calendario y radar. Exige sesión (AuthInterceptor) y limita los datos según el rol. */
@RestController
@RequestMapping("/api")
public class ApiController {

    private final EstadisticasService estadisticas;

    public ApiController(EstadisticasService estadisticas) {
        this.estadisticas = estadisticas;
    }

    @GetMapping("/estadisticas/resumen")
    public Map<String, Object> resumen(@RequestParam(defaultValue = "semana") String periodo,
                                       @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion sesion) {
        return estadisticas.resumen(periodo, sesion);
    }

    @GetMapping("/estadisticas/calendario")
    public Map<String, Object> calendario(@RequestParam(required = false) String mes,
                                          @SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion sesion) {
        exigirRol(sesion, EnumSet.of(Rol.PLANIFICADOR_RUTAS));
        return estadisticas.calendario(mes);
    }

    @GetMapping("/seguimiento/mapa")
    public Map<String, Object> mapa(@SessionAttribute(UsuarioSesion.ATRIBUTO) UsuarioSesion sesion) {
        exigirRol(sesion, EnumSet.of(Rol.ADMINISTRADOR, Rol.PLANIFICADOR_RUTAS, Rol.DESPACHADOR, Rol.PILOTO));
        return estadisticas.mapa(sesion);
    }

    private void exigirRol(UsuarioSesion sesion, Set<Rol> permitidos) {
        if (!permitidos.contains(sesion.getRol())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }
}
