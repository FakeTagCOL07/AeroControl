package co.edu.uts.aerocontrol;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import co.edu.uts.aerocontrol.service.ClimaService;

/** Pruebas unitarias independientes de MySQL para las reglas meteorológicas configuradas. */
class AeroControlApplicationTests {

    private final ClimaService clima = new ClimaService(null, null, null, null, null, 5.0, 50.0);

    @Test
    void climaEsAptoCuandoCumpleAmbosLimitesIncluidos() {
        assertTrue(clima.esApto(5.0, 50.0));
        assertTrue(clima.esApto(12.0, 20.0));
    }

    @Test
    void climaNoEsAptoSiVisibilidadEsInsuficienteOVientoExcesivo() {
        assertFalse(clima.esApto(4.99, 20.0));
        assertFalse(clima.esApto(8.0, 50.01));
    }
}
