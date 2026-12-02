package co.edu.uts.aerocontrol.controller;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import co.edu.uts.aerocontrol.dto.ClimaAeropuerto;
import co.edu.uts.aerocontrol.model.Aeropuerto;
import co.edu.uts.aerocontrol.model.ReporteClima;
import co.edu.uts.aerocontrol.repository.AeropuertoRepository;
import co.edu.uts.aerocontrol.repository.ReporteClimaRepository;
import co.edu.uts.aerocontrol.service.ClimaService;

/** Centro meteorológico: última condición de cada aeropuerto (lectura para todos los roles). */
@Controller
public class ClimaCentroController {

    private final AeropuertoRepository aeropuertos;
    private final ReporteClimaRepository reportes;
    private final ClimaService climaService;

    public ClimaCentroController(AeropuertoRepository aeropuertos, ReporteClimaRepository reportes,
                                 ClimaService climaService) {
        this.aeropuertos = aeropuertos;
        this.reportes = reportes;
        this.climaService = climaService;
    }

    @GetMapping("/clima")
    public String centro(Model model) {
        double visMin = climaService.getVisibilidadMinimaKm();
        double vientoMax = climaService.getVientoMaximoKmh();

        List<ClimaAeropuerto> tarjetas = new ArrayList<>();
        for (Aeropuerto a : aeropuertos.findAll()) {
            ReporteClima r = reportes.findFirstByAeropuertoIdOrderByFechaReporteDescIdDesc(a.getId()).orElse(null);
            if (r == null) {
                tarjetas.add(new ClimaAeropuerto(a.getCodigo(), a.getCiudad(), a.getNombre(), false, null,
                        0, 0, "Sin reportes", true, null, "cloud-slash", List.of()));
                continue;
            }
            List<String> motivos = new ArrayList<>();
            if (r.getVisibilidadKm() < visMin) {
                motivos.add("Visibilidad " + r.getVisibilidadKm() + " km (mínimo " + visMin + " km)");
            }
            if (r.getVientoKmh() > vientoMax) {
                motivos.add("Viento " + r.getVientoKmh() + " km/h (máximo " + vientoMax + " km/h)");
            }
            tarjetas.add(new ClimaAeropuerto(a.getCodigo(), a.getCiudad(), a.getNombre(), true,
                    r.getTemperaturaC(), r.getVientoKmh(), r.getVisibilidadKm(), r.getCondicion(),
                    r.isApto(), r.getFechaReporte(), icono(r.getCondicion()), motivos));
        }
        tarjetas.sort(Comparator.comparing(ClimaAeropuerto::isApto).thenComparing(ClimaAeropuerto::getCodigo));

        model.addAttribute("tarjetas", tarjetas);
        model.addAttribute("alertas", tarjetas.stream().filter(t -> t.isHayDatos() && !t.isApto()).toList());
        model.addAttribute("visMin", visMin);
        model.addAttribute("vientoMax", vientoMax);
        model.addAttribute("recientes", reportes.findAll(
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "fechaReporte", "id"))).getContent());
        return "clima";
    }

    private static String icono(String condicion) {
        String c = condicion == null ? "" : condicion.toLowerCase(Locale.ROOT);
        if (c.contains("torment") || c.contains("electric")) return "cloud-lightning-rain";
        if (c.contains("lluv") || c.contains("llovi") || c.contains("chubasco")) return "cloud-rain-heavy";
        if (c.contains("niebl") || c.contains("neblina") || c.contains("bruma")) return "cloud-fog2";
        if (c.contains("parcial")) return "cloud-sun";
        if (c.contains("nub")) return "clouds";
        if (c.contains("despej") || c.contains("sol")) return "brightness-high";
        if (c.contains("viento")) return "wind";
        return "cloud-sun";
    }
}
