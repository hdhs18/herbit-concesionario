package com.autoconcesionario.controller;

import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.entity.Vehiculo;
import com.autoconcesionario.repository.VehiculoRepository;
import com.autoconcesionario.service.CampanaService;
import com.autoconcesionario.service.PromocionService;
import com.autoconcesionario.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/novedades")
@RequiredArgsConstructor
public class CampanaController {

    private final CampanaService campanaService;
    private final PromocionService promocionService;
    private final UsuarioService usuarioService;
    private final VehiculoRepository vehiculoRepository;

    @GetMapping
    public String novedades(Model model, Authentication auth) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName()).orElseThrow();
        List<Vehiculo> vehiculos = vehiculoRepository.findByUsuarioAndActivoTrue(usuario);

        // Campañas relevantes para las marcas del cliente
        if (!vehiculos.isEmpty()) {
            String marcaPrincipal = vehiculos.get(0).getMarca();
            model.addAttribute("campanas", campanaService.listarPorMarca(marcaPrincipal));
        } else {
            model.addAttribute("campanas", campanaService.listarActivas());
        }

        model.addAttribute("promociones", promocionService.listarVigentes());
        return "novedades/lista";
    }
}
