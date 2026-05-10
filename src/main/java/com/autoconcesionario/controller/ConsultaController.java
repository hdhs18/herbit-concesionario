package com.autoconcesionario.controller;

import com.autoconcesionario.entity.Consulta;
import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.service.ConsultaService;
import com.autoconcesionario.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/consultas")
@RequiredArgsConstructor
public class ConsultaController {

    private final ConsultaService consultaService;
    private final UsuarioService usuarioService;

    @GetMapping
    public String misConsultas(Model model, Authentication auth) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName()).orElseThrow();
        model.addAttribute("consultas", consultaService.listarPorUsuario(usuario));
        return "consultas/lista";
    }

    @GetMapping("/nueva")
    public String nuevaConsulta() {
        return "consultas/nueva";
    }

    @PostMapping("/guardar")
    public String guardarConsulta(@RequestParam String categoria,
                                  @RequestParam String asunto,
                                  @RequestParam String mensaje,
                                  Authentication auth,
                                  RedirectAttributes ra) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName()).orElseThrow();
        Consulta consulta = new Consulta();
        consulta.setUsuario(usuario);
        consulta.setCategoria(categoria);
        consulta.setAsunto(asunto);
        consulta.setMensaje(mensaje);
        consultaService.guardar(consulta);
        ra.addFlashAttribute("mensaje", "Tu consulta fue enviada. Te responderemos pronto.");
        return "redirect:/consultas";
    }
}
