package com.autoconcesionario.controller;

import com.autoconcesionario.entity.Mantenimiento;
import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.entity.Vehiculo;
import com.autoconcesionario.repository.VehiculoRepository;
import com.autoconcesionario.service.MantenimientoService;
import com.autoconcesionario.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/mantenimiento")
@RequiredArgsConstructor
public class MantenimientoController {

    private final MantenimientoService mantenimientoService;
    private final VehiculoRepository vehiculoRepository;
    private final UsuarioService usuarioService;

    @GetMapping
    public String miMantenimiento(Model model, Authentication auth) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName()).orElseThrow();
        model.addAttribute("vehiculos", vehiculoRepository.findByUsuarioAndActivoTrue(usuario));
        return "mantenimiento/lista";
    }

    @GetMapping("/vehiculo/{vehiculoId}")
    public String historialVehiculo(@PathVariable Long vehiculoId, Model model, Authentication auth) {
        Vehiculo vehiculo = vehiculoRepository.findById(vehiculoId).orElseThrow();
        model.addAttribute("vehiculo", vehiculo);
        model.addAttribute("historial", mantenimientoService.listarPorVehiculo(vehiculo));
        model.addAttribute("ultimo", mantenimientoService.ultimoServicio(vehiculo).orElse(null));
        return "mantenimiento/historial";
    }

    @GetMapping("/nuevo/{vehiculoId}")
    public String nuevoMantenimiento(@PathVariable Long vehiculoId, Model model) {
        Vehiculo vehiculo = vehiculoRepository.findById(vehiculoId).orElseThrow();
        model.addAttribute("vehiculo", vehiculo);
        return "mantenimiento/form";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam Long vehiculoId,
                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaUltimoServicio,
                          @RequestParam Integer kmUltimoServicio,
                          @RequestParam Integer kmProximoServicio,
                          @RequestParam(required = false) String descripcionServicio,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaProximoServicio,
                          @RequestParam(required = false) String taller,
                          @RequestParam(required = false) Double costo,
                          RedirectAttributes ra) {
        Vehiculo vehiculo = vehiculoRepository.findById(vehiculoId).orElseThrow();
        Mantenimiento m = new Mantenimiento();
        m.setVehiculo(vehiculo);
        m.setFechaUltimoServicio(fechaUltimoServicio);
        m.setKmUltimoServicio(kmUltimoServicio);
        m.setKmProximoServicio(kmProximoServicio);
        m.setDescripcionServicio(descripcionServicio);
        m.setFechaProximoServicio(fechaProximoServicio);
        m.setTaller(taller);
        m.setCosto(costo);
        mantenimientoService.guardar(m);
        ra.addFlashAttribute("mensaje", "Servicio registrado correctamente.");
        return "redirect:/mantenimiento/vehiculo/" + vehiculoId;
    }
}
