package co.edu.uts.aerocontrol.controller;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import co.edu.uts.aerocontrol.model.Licencia;
import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.model.Vuelo;
import co.edu.uts.aerocontrol.model.enums.EstadoVuelo;
import co.edu.uts.aerocontrol.model.enums.Rol;
import co.edu.uts.aerocontrol.repository.CheckinOperativoRepository;
import co.edu.uts.aerocontrol.repository.LicenciaRepository;
import co.edu.uts.aerocontrol.repository.UsuarioRepository;
import co.edu.uts.aerocontrol.repository.VueloRepository;

/**
 * Landing page pública ("/"). Solo lee conteos de los repositorios existentes:
 * no hay servicio de negocio nuevo ni servlet manual.
 */
@Controller
public class MainController {

    private final VueloRepository vuelos;
    private final UsuarioRepository usuarios;
    private final LicenciaRepository licencias;
    private final CheckinOperativoRepository checkins;

    @Value("${aerocontrol.contacto.correo:aerocontrol@uts.edu.co}")
    private String contactoCorreo;
    @Value("${aerocontrol.contacto.telefono:+57 607 000 0000}")
    private String contactoTelefono;
    @Value("${aerocontrol.contacto.direccion:Bucaramanga, Santander, Colombia}")
    private String contactoDireccion;

    public MainController(VueloRepository vuelos, UsuarioRepository usuarios,
                          LicenciaRepository licencias, CheckinOperativoRepository checkins) {
        this.vuelos = vuelos;
        this.usuarios = usuarios;
        this.licencias = licencias;
        this.checkins = checkins;
    }

    @GetMapping("/")
    public String landing(Model model) {
        List<Vuelo> todos = vuelos.findAll();
        List<Licencia> lics = licencias.findAll();
        LocalDate hoy = LocalDate.now(ZoneOffset.UTC);

        long programados = todos.stream().filter(v -> v.getEstado() != EstadoVuelo.CANCELADO).count();
        long tripulantes = usuarios.findByRol(Rol.PILOTO).stream().filter(Usuario::isActivo).count();
        long verificadas = licencias.countByValidadaTrue();
        long supervisadas = checkins.count();

        // Estados de vuelo
        List<String> estLabels = new ArrayList<>();
        List<Long> estValores = new ArrayList<>();
        for (EstadoVuelo e : EstadoVuelo.values()) {
            estLabels.add(switch (e) {
                case PROGRAMADO -> "Programados";
                case EN_VALIDACION -> "En validación";
                case BLOQUEADO_CLIMA -> "Retenidos";
                case APROBADO -> "Aprobados";
                case CANCELADO -> "Cancelados";
            });
            estValores.add(vuelos.countByEstado(e));
        }

        // Licencias: vigentes / por vencer / vencidas
        long vigentes = lics.stream().filter(l -> l.getFechaVencimiento().isAfter(hoy.plusDays(30))).count();
        long porVencer = lics.stream().filter(l -> !l.getFechaVencimiento().isBefore(hoy)
                && !l.getFechaVencimiento().isAfter(hoy.plusDays(30))).count();
        long vencidas = lics.stream().filter(l -> l.getFechaVencimiento().isBefore(hoy)).count();
        List<Long> licValores = new ArrayList<>(List.of(vigentes, porVencer, vencidas));

        // Vuelos de los próximos 7 días
        List<String> semLabels = new ArrayList<>();
        List<Long> semValores = new ArrayList<>();
        for (int d = 0; d < 7; d++) {
            LocalDate dia = hoy.plusDays(d);
            semLabels.add(dia.getDayOfWeek().getDisplayName(TextStyle.SHORT, new Locale("es", "CO")) + " " + dia.getDayOfMonth());
            semValores.add(todos.stream()
                    .filter(v -> v.getEstado() != EstadoVuelo.CANCELADO && v.getSalidaUtc().toLocalDate().equals(dia))
                    .count());
        }

        // La página pública nunca fabrica indicadores: si no hay registros, muestra ceros y estados vacíos.
        boolean sinRegistros = todos.isEmpty() && lics.isEmpty();

        model.addAttribute("sinRegistros", sinRegistros);
        model.addAttribute("kProgramados", programados);
        model.addAttribute("kTripulantes", tripulantes);
        model.addAttribute("kVerificadas", verificadas);
        model.addAttribute("kSupervisadas", supervisadas);
        model.addAttribute("estLabels", estLabels);
        model.addAttribute("estValores", estValores);
        model.addAttribute("licLabels", List.of("Vigentes", "Por vencer", "Vencidas"));
        model.addAttribute("licValores", licValores);
        model.addAttribute("semLabels", semLabels);
        model.addAttribute("semValores", semValores);
        model.addAttribute("contactoCorreo", contactoCorreo);
        model.addAttribute("contactoTelefono", contactoTelefono);
        model.addAttribute("contactoDireccion", contactoDireccion);
        return "landing";
    }
}
