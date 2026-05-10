package com.autoconcesionario.controller;

import com.autoconcesionario.entity.*;
import com.autoconcesionario.repository.*;
import com.autoconcesionario.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UsuarioRepository usuarioRepository;
    private final VehiculoRepository vehiculoRepository;
    private final DocumentoVehiculoRepository documentoRepository;
    private final CitaService citaService;
    private final ConsultaService consultaService;
    private final PromocionService promocionService;
    private final CampanaService campanaService;

    // ──────────────────────────────────────────────
    // DASHBOARD ADMIN
    // ──────────────────────────────────────────────

    @GetMapping
    public String dashboardAdmin(Model model) {
        LocalDate hoy = LocalDate.now();

        model.addAttribute("totalClientes", usuarioRepository.countByRol("CLIENTE"));
        model.addAttribute("totalVehiculos", vehiculoRepository.count());
        model.addAttribute("citasPendientes", citaService.contarPendientes());
        model.addAttribute("consultasAbiertas", consultaService.contarAbiertas());

        // Documentos próximos a vencer (30 días) para la tabla de alertas
        List<DocumentoVehiculo> alertas = documentoRepository.findProximosVencer(hoy, hoy.plusDays(30));
        List<DocumentoVehiculo> vencidos = documentoRepository.findVencidos(hoy);
        model.addAttribute("alertasDocumentos", alertas);
        model.addAttribute("vencidos", vencidos);

        // Citas del día
        model.addAttribute("citasHoy", citaService.listarDelDia());

        // Consultas abiertas recientes
        model.addAttribute("consultasRecientes", consultaService.listarAbiertas());

        return "admin/dashboard";
    }

    // ──────────────────────────────────────────────
    // CLIENTES
    // ──────────────────────────────────────────────

    @GetMapping("/clientes")
    public String listarClientes(Model model) {
        model.addAttribute("clientes", usuarioRepository.findByRolAndActivoTrue("CLIENTE"));
        return "admin/clientes";
    }

    @GetMapping("/clientes/{id}")
    public String detalleCliente(@PathVariable Long id, Model model) {
        Usuario cliente = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado"));
        model.addAttribute("cliente", cliente);
        model.addAttribute("vehiculos", vehiculoRepository.findByUsuarioAndActivoTrue(cliente));
        model.addAttribute("citas", citaService.listarPorUsuario(cliente));
        model.addAttribute("consultas", consultaService.listarPorUsuario(cliente));
        return "admin/cliente-detalle";
    }

    @PostMapping("/clientes/{id}/desactivar")
    public String desactivarCliente(@PathVariable Long id, RedirectAttributes ra) {
        usuarioRepository.findById(id).ifPresent(u -> {
            u.setActivo(false);
            usuarioRepository.save(u);
        });
        ra.addFlashAttribute("mensaje", "Cliente desactivado.");
        return "redirect:/admin/clientes";
    }

    // ──────────────────────────────────────────────
    // GESTIÓN DE CITAS (admin)
    // ──────────────────────────────────────────────

    @GetMapping("/citas")
    public String listarCitas(Model model) {
        model.addAttribute("citas", citaService.listarTodas());
        return "admin/citas";
    }

    @PostMapping("/citas/{id}/estado")
    public String cambiarEstadoCita(@PathVariable Long id,
                                    @RequestParam String estado,
                                    @RequestParam(required = false) String observacion,
                                    RedirectAttributes ra) {
        citaService.cambiarEstado(id, estado, observacion);
        ra.addFlashAttribute("mensaje", "Cita actualizada a: " + estado);
        return "redirect:/admin/citas";
    }

    // ──────────────────────────────────────────────
    // GESTIÓN DE CONSULTAS (admin)
    // ──────────────────────────────────────────────

    @GetMapping("/consultas")
    public String listarConsultas(Model model) {
        model.addAttribute("consultas", consultaService.listarTodas());
        return "admin/consultas";
    }

    @GetMapping("/consultas/{id}")
    public String verConsulta(@PathVariable Long id, Model model) {
        Consulta consulta = consultaService.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Consulta no encontrada"));
        model.addAttribute("consulta", consulta);
        return "admin/consulta-responder";
    }

    @PostMapping("/consultas/{id}/responder")
    public String responderConsulta(@PathVariable Long id,
                                    @RequestParam String respuesta,
                                    RedirectAttributes ra) {
        consultaService.responder(id, respuesta);
        ra.addFlashAttribute("mensaje", "Respuesta enviada al cliente por email.");
        return "redirect:/admin/consultas";
    }

    // ──────────────────────────────────────────────
    // PROMOCIONES (admin)
    // ──────────────────────────────────────────────

    @GetMapping("/promociones")
    public String listarPromociones(Model model) {
        model.addAttribute("promociones", promocionService.listarTodas());
        return "admin/promociones";
    }

    @GetMapping("/promociones/nueva")
    public String nuevaPromocion(Model model) {
        model.addAttribute("promocion", new Promocion());
        return "admin/promocion-form";
    }

    @PostMapping("/promociones/guardar")
    public String guardarPromocion(@RequestParam String titulo,
                                   @RequestParam String descripcion,
                                   @RequestParam String tipo,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
                                   @RequestParam(defaultValue = "TODOS") String destinatarios,
                                   RedirectAttributes ra) {
        Promocion p = new Promocion();
        p.setTitulo(titulo);
        p.setDescripcion(descripcion);
        p.setTipo(tipo);
        p.setFechaInicio(fechaInicio);
        p.setFechaFin(fechaFin);
        p.setDestinatarios(destinatarios);
        promocionService.guardar(p);
        ra.addFlashAttribute("mensaje", "Promoción creada. Puedes enviarla cuando quieras.");
        return "redirect:/admin/promociones";
    }

    @PostMapping("/promociones/{id}/enviar")
    public String enviarPromocion(@PathVariable Long id, RedirectAttributes ra) {
        int enviados = promocionService.enviarPromocion(id);
        ra.addFlashAttribute("mensaje", "Promoción enviada a " + enviados + " clientes.");
        return "redirect:/admin/promociones";
    }

    @PostMapping("/promociones/{id}/desactivar")
    public String desactivarPromocion(@PathVariable Long id, RedirectAttributes ra) {
        promocionService.desactivar(id);
        ra.addFlashAttribute("mensaje", "Promoción desactivada.");
        return "redirect:/admin/promociones";
    }

    // ──────────────────────────────────────────────
    // CAMPAÑAS DE SEGURIDAD (admin)
    // ──────────────────────────────────────────────

    @GetMapping("/campanas")
    public String listarCampanas(Model model) {
        model.addAttribute("campanas", campanaService.listarTodas());
        return "admin/campanas";
    }

    @GetMapping("/campanas/nueva")
    public String nuevaCampana(Model model) {
        model.addAttribute("campana", new CampanaSeguridad());
        return "admin/campana-form";
    }

    @PostMapping("/campanas/guardar")
    public String guardarCampana(@RequestParam String titulo,
                                 @RequestParam String descripcion,
                                 @RequestParam(required = false) String marcaAfectada,
                                 @RequestParam(required = false) String modelosAfectados,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaPublicacion,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaVigencia,
                                 @RequestParam(defaultValue = "INFORMATIVA") String tipo,
                                 RedirectAttributes ra) {
        CampanaSeguridad c = new CampanaSeguridad();
        c.setTitulo(titulo);
        c.setDescripcion(descripcion);
        c.setMarcaAfectada(marcaAfectada);
        c.setModelosAfectados(modelosAfectados);
        c.setFechaPublicacion(fechaPublicacion);
        c.setFechaVigencia(fechaVigencia);
        c.setTipo(tipo);
        campanaService.guardar(c);
        ra.addFlashAttribute("mensaje", "Campaña publicada.");
        return "redirect:/admin/campanas";
    }

    @PostMapping("/campanas/{id}/desactivar")
    public String desactivarCampana(@PathVariable Long id, RedirectAttributes ra) {
        campanaService.desactivar(id);
        ra.addFlashAttribute("mensaje", "Campaña desactivada.");
        return "redirect:/admin/campanas";
    }

    // ──────────────────────────────────────────────
    // PANEL DE ALERTAS GLOBAL
    // ──────────────────────────────────────────────

    @GetMapping("/alertas")
    public String panelAlertas(Model model) {
        LocalDate hoy = LocalDate.now();
        model.addAttribute("vencidos", documentoRepository.findVencidos(hoy));
        model.addAttribute("proximos30", documentoRepository.findProximosVencer(hoy, hoy.plusDays(30)));
        model.addAttribute("proximos15", documentoRepository.findProximosVencer(hoy, hoy.plusDays(15)));
        return "admin/alertas";
    }
}
