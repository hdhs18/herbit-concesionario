package com.autoconcesionario.controller;

import com.autoconcesionario.entity.Consulta;
import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.entity.Vehiculo;
import com.autoconcesionario.repository.VehiculoRepository;
import com.autoconcesionario.service.ConsultaService;
import com.autoconcesionario.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/consultas")
@RequiredArgsConstructor
public class ConsultaController {

    private final ConsultaService consultaService;
    private final UsuarioService usuarioService;
    private final VehiculoRepository vehiculoRepository;

    // ── Lista de consultas del cliente ────────────────────────────────────
    @GetMapping
    public String misConsultas(Model model, Authentication auth) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName()).orElseThrow();
        model.addAttribute("consultas", consultaService.listarPorUsuario(usuario));
        return "consultas/lista";
    }

    // ── Formulario nueva consulta ─────────────────────────────────────────
    @GetMapping("/nueva")
    public String nuevaConsulta(Model model, Authentication auth) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName()).orElseThrow();
        List<Vehiculo> vehiculos = vehiculoRepository.findByUsuarioAndActivoTrue(usuario);
        model.addAttribute("vehiculos", vehiculos);
        return "consultas/nueva";
    }

    // ── Guardar consulta → Sofía responde automáticamente ────────────────
    @PostMapping("/guardar")
    public String guardarConsulta(@RequestParam String categoria,
                                  @RequestParam String asunto,
                                  @RequestParam String mensaje,
                                  Authentication auth,
                                  RedirectAttributes ra) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName()).orElseThrow();
        List<Vehiculo> vehiculos = vehiculoRepository.findByUsuarioAndActivoTrue(usuario);

        Consulta consulta = new Consulta();
        consulta.setUsuario(usuario);
        consulta.setCategoria(categoria);
        consulta.setAsunto(asunto);
        consulta.setMensaje(mensaje);

        // guardar() llama a Gemini internamente y guarda la respuesta IA
        consultaService.guardar(consulta, vehiculos);

        ra.addFlashAttribute("mensaje", "✅ Consulta enviada — Sofía ya te respondió abajo.");
        return "redirect:/consultas";
    }
}
