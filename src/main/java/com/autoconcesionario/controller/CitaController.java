package com.autoconcesionario.controller;

import com.autoconcesionario.entity.Cita;
import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.repository.VehiculoRepository;
import com.autoconcesionario.service.CitaService;
import com.autoconcesionario.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;

@Controller
@RequestMapping("/citas")
@RequiredArgsConstructor
public class CitaController {

    private final CitaService citaService;
    private final UsuarioService usuarioService;
    private final VehiculoRepository vehiculoRepository;

    @GetMapping
    public String misCitas(Model model, Authentication auth) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName()).orElseThrow();
        model.addAttribute("citas", citaService.listarPorUsuario(usuario));
        return "citas/lista";
    }

    @GetMapping("/nueva")
    public String nuevaCita(Model model, Authentication auth) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName()).orElseThrow();
        model.addAttribute("vehiculos", vehiculoRepository.findByUsuarioAndActivoTrue(usuario));
        model.addAttribute("fechaMin", LocalDate.now().plusDays(1).toString());
        return "citas/nueva";
    }

    @PostMapping("/guardar")
    public String guardarCita(@RequestParam String tipo,
                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime hora,
                              @RequestParam(required = false) Long vehiculoId,
                              @RequestParam(required = false) String descripcion,
                              Authentication auth,
                              RedirectAttributes ra) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName()).orElseThrow();
        Cita cita = new Cita();
        cita.setUsuario(usuario);
        cita.setTipo(tipo);
        cita.setFecha(fecha);
        cita.setHora(hora);
        cita.setDescripcion(descripcion);
        if (vehiculoId != null) {
            vehiculoRepository.findById(vehiculoId).ifPresent(cita::setVehiculo);
        }
        citaService.guardar(cita);
        ra.addFlashAttribute("mensaje", "¡Cita solicitada! Te notificaremos cuando sea confirmada.");
        return "redirect:/citas";
    }
}
