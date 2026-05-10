package com.autoconcesionario.controller;

import com.autoconcesionario.entity.DocumentoVehiculo;
import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.entity.Vehiculo;
import com.autoconcesionario.repository.DocumentoVehiculoRepository;
import com.autoconcesionario.repository.VehiculoRepository;
import com.autoconcesionario.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequiredArgsConstructor
@Slf4j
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
        try {
            Usuario usuario = usuarioService.buscarPorEmail(authentication.getName()).orElse(null);
            if (usuario == null) return "redirect:/login";

            model.addAttribute("usuario", usuario);

            // ── Vehículos del cliente ──────────────────────────────────
            List<Vehiculo> vehiculos = vehiculoRepository.findByUsuarioAndActivoTrue(usuario);
            model.addAttribute("vehiculos", vehiculos);
            model.addAttribute("totalVehiculos", vehiculos.size());

            // ── Documentos: alertas de vencimiento ────────────────────
            LocalDate hoy = LocalDate.now();
            List<DocumentoVehiculo> docsVencidos  = Collections.emptyList();
            List<DocumentoVehiculo> docsProximos  = Collections.emptyList();

            try {
                List<DocumentoVehiculo> docsUsuario =
                        documentoRepository.findByVehiculoUsuarioIdAndActivoTrue(usuario.getId());

                docsVencidos = docsUsuario.stream()
                        .filter(d -> d.getFechaVencimiento() != null
                                     && d.getFechaVencimiento().isBefore(hoy))
                        .collect(Collectors.toList());

                docsProximos = docsUsuario.stream()
                        .filter(d -> {
                            if (d.getFechaVencimiento() == null) return false;
                            long dias = d.getDiasParaVencer();
                            return dias >= 0 && dias <= 30;
                        })
                        .collect(Collectors.toList());
            } catch (Exception e) {
                log.warn("Error cargando documentos del dashboard: {}", e.getMessage());
            }

            model.addAttribute("docsVencidos", docsVencidos);
            model.addAttribute("docsProximos", docsProximos);
            model.addAttribute("totalAlertas", docsVencidos.size() + docsProximos.size());

            // ── Citas recientes ───────────────────────────────────────
            try {
                List<?> citas = citaService.listarPorUsuario(usuario);
                model.addAttribute("citas", citas.stream().limit(3).collect(Collectors.toList()));
                model.addAttribute("totalCitas", citas.size());
            } catch (Exception e) {
                log.warn("Error cargando citas: {}", e.getMessage());
                model.addAttribute("citas", Collections.emptyList());
                model.addAttribute("totalCitas", 0);
            }

            // ── Consultas pendientes ──────────────────────────────────
            try {
                long consultasPendientes = consultaService.listarPorUsuario(usuario).stream()
                        .filter(c -> !"RESUELTA".equals(c.getEstado()))
                        .count();
                model.addAttribute("consultasPendientes", consultasPendientes);
            } catch (Exception e) {
                log.warn("Error cargando consultas: {}", e.getMessage());
                model.addAttribute("consultasPendientes", 0L);
            }

            // ── Promociones vigentes ──────────────────────────────────
            try {
                model.addAttribute("promociones", promocionService.listarVigentes());
            } catch (Exception e) {
                log.warn("Error cargando promociones: {}", e.getMessage());
                model.addAttribute("promociones", Collections.emptyList());
            }

            // ── Campañas activas ──────────────────────────────────────
            try {
                if (!vehiculos.isEmpty()) {
                    String marcaPrincipal = vehiculos.get(0).getMarca();
                    model.addAttribute("campanas", campanaService.listarPorMarca(marcaPrincipal));
                } else {
                    model.addAttribute("campanas", campanaService.listarActivas());
                }
            } catch (Exception e) {
                log.warn("Error cargando campañas: {}", e.getMessage());
                model.addAttribute("campanas", Collections.emptyList());
            }

            return "dashboard";

        } catch (Exception e) {
            log.error("Error crítico en dashboard: {}", e.getMessage(), e);
            model.addAttribute("campanas",    Collections.emptyList());
            model.addAttribute("promociones", Collections.emptyList());
            model.addAttribute("citas",       Collections.emptyList());
            model.addAttribute("docsVencidos",  Collections.emptyList());
            model.addAttribute("docsProximos",  Collections.emptyList());
            model.addAttribute("totalAlertas",  0);
            model.addAttribute("totalCitas",    0);
            model.addAttribute("totalVehiculos", 0);
            model.addAttribute("consultasPendientes", 0L);
            return "dashboard";
        }
    }
}
