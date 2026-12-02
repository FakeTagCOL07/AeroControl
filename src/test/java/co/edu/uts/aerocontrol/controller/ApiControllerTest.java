package co.edu.uts.aerocontrol.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.model.enums.Rol;
import co.edu.uts.aerocontrol.security.UsuarioSesion;
import co.edu.uts.aerocontrol.service.EstadisticasService;

class ApiControllerTest {

    private final EstadisticasService estadisticas = mock(EstadisticasService.class);
    private final ApiController controller = new ApiController(estadisticas);

    @Test
    void calendarioSoloPermitePlanificador() {
        UsuarioSesion piloto = sesion(Rol.PILOTO);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.calendario("2026-12", piloto));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void calendarioPermitePlanificador() {
        UsuarioSesion planificador = sesion(Rol.PLANIFICADOR_RUTAS);
        when(estadisticas.calendario("2026-12")).thenReturn(Map.of("mes", "2026-12"));
        assertEquals("2026-12", controller.calendario("2026-12", planificador).get("mes"));
    }

    @Test
    void mapaNoExponeVuelosAUnPiloto() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.mapa(sesion(Rol.PILOTO)));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    private UsuarioSesion sesion(Rol rol) {
        Usuario usuario = new Usuario();
        usuario.setId(10L);
        usuario.setRol(rol);
        return new UsuarioSesion(usuario);
    }
}
