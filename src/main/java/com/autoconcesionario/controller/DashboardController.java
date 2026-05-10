package com.autoconcesionario.controller;

import com.autoconcesionario.entity.DocumentoVehiculo;
import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.entity.Vehiculo;
import com.autoconcesionario.repository.DocumentoVehiculoRepository;
import com.autoconcesionario.repository.VehiculoRepository;
import com.autoconcesionario.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final UsuarioService usuarioService;
    private final VehiculoRepository vehiculoRepository;
    private final DocumentoVehiculoRepository documentoRepository;
    private final CitaService citaService;
    private final ConsultaService consultaService;
    private final PromocionService promocionService;
    private final CampanaService campanaService;
    private final MantenimientoService mantenimientoService;

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {

        Usuario usuario = usuarioService.buscarPorEmail(authentication.getName()).orElse(null);
        if (usuario == null) return "redirect:/login";

        model.addAttribute("usuario", usuario);

        // ── Vehículos del cliente ──────────────────────────────────────
        List<Vehiculo> vehiculos = vehiculoRepository.findByUsuarioAndActivoTrue(usuario);
        model.addAttribute("vehiculos", vehiculos);
        model.addAttribute("totalVehiculos", vehiculos.size());

        // ── Documentos: alertas de vencimiento ────────────────────────
        List<DocumentoVehiculo> docsUsuario =
                documentoRepository.findByVehiculoUsuarioIdAndActivoTrue(usuario.getId());

        LocalDate hoy = LocalDate.now();

        List<DocumentoVehiculo> docsVencidos = docsUsuario.stream()
                .filter(d -> d.getFechaVencimiento().isBefore(hoy))
                .collect(Collectors.toList());

        List<DocumentoVehiculo> docsProximos = docsUsuario.stream()
                .filter(d -> {
                    long dias = d.getDiasParaVencer();
                    return dias >= 0 && dias <= 30;
                })
                .collect(Collectors.toList());

        model.addAttribute("docsVencidos",  docsVencidos);
        model.addAttribute("docsProximos",  docsProximos);
        model.addAttribute("totalAlertas",  docsVencidos.size() + docsProximos.size());

        // ── Citas recientes ───────────────────────────────────────────
        List<?> citas = citaService.listarPorUsuario(usuario);
        model.addAttribute("citas", citas.stream().limit(3).collect(Collectors.toList()));
        model.addAttribute("totalCitas", citas.size());

        // ── Consultas pendientes ──────────────────────────────────────
        long consultasPendientes = consultaService.listarPorUsuario(usuario).stream()
                .filter(c -> !"RESUELTA".equals(c.getEstado()))
                .count();
        model.addAttribute("consultasPendientes", consultasPendientes);

        // ── Promociones vigentes ──────────────────────────────────────
        model.addAttribute("promociones", promocionService.listarVigentes());

        // ── Campañas activas (relevantes para las marcas del cliente) ─
        if (!vehiculos.isEmpty()) {
            String marcaPrincipal = vehiculos.get(0).getMarca();
            model.addAttribute("campanas", campanaService.listarPorMarca(marcaPrincipal));
        } else {
            model.addAttribute("campanas", campanaService.listarActivas());
        }

        return "dashboard";
    }
}
