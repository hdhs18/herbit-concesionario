package com.autoconcesionario.controller;

import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.entity.Vehiculo;
import com.autoconcesionario.service.UsuarioService;
import com.autoconcesionario.service.VehiculoService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/vehiculos")
public class VehiculoController {

    private final VehiculoService vehiculoService;
    private final UsuarioService usuarioService;

    public VehiculoController(VehiculoService vehiculoService,
                              UsuarioService usuarioService) {
        this.vehiculoService = vehiculoService;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listar(Authentication auth, Model model) {
        usuarioService.buscarPorEmail(auth.getName()).ifPresent(usuario -> {
            model.addAttribute("vehiculos",
                    vehiculoService.obtenerVehiculosDeUsuario(usuario.getId()));
            model.addAttribute("usuario", usuario);
        });
        return "vehiculos/lista";
    }

    @GetMapping("/nuevo")
    public String mostrarFormulario(Model model) {
        model.addAttribute("vehiculo", new Vehiculo());
        return "vehiculos/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(
            @ModelAttribute Vehiculo vehiculo,
            Authentication auth,
            RedirectAttributes redirectAttributes) {

        try {
            if (vehiculoService.existePlaca(vehiculo.getPlaca()) && vehiculo.getId() == null) {
                redirectAttributes.addFlashAttribute("error",
                        "Ya existe un vehículo con esa placa");
                return "redirect:/vehiculos/nuevo";
            }

            Usuario usuario = usuarioService.buscarPorEmail(auth.getName())
                    .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

            vehiculo.setUsuario(usuario);
            vehiculoService.guardar(vehiculo);

            redirectAttributes.addFlashAttribute("mensaje",
                    "✅ Vehículo guardado correctamente");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "❌ Error al guardar: " + e.getMessage());
        }

        return "redirect:/vehiculos";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id,
                           RedirectAttributes redirectAttributes) {
        vehiculoService.eliminar(id);
        redirectAttributes.addFlashAttribute("mensaje", "✅ Vehículo eliminado");
        return "redirect:/vehiculos";
    }
}