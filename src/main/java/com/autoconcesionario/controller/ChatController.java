package com.autoconcesionario.controller;

import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.entity.Vehiculo;
import com.autoconcesionario.repository.VehiculoRepository;
import com.autoconcesionario.service.GeminiService;
import com.autoconcesionario.service.UsuarioService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Slf4j
public class ChatController {

    private final GeminiService geminiService;
    private final UsuarioService usuarioService;
    private final VehiculoRepository vehiculoRepository;

    private static final String SESSION_HISTORY = "sofiaHistory";
    private static final String SESSION_NOMBRE  = "sofiaNombre";
    private static final String SESSION_VEHS    = "sofiaVehiculos";

    // ── Enviar mensaje ─────────────────────────────────────────────────────
    @PostMapping("/send")
    public ResponseEntity<Map<String, String>> send(
            @RequestBody Map<String, String> body,
            Authentication authentication,
            HttpSession session) {

        String mensaje = body.getOrDefault("mensaje", "").trim();
        if (mensaje.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Mensaje vacío"));
        }

        // Datos del cliente (cacheados en sesión para no ir a BD en cada mensaje)
        String nombreCliente  = (String) session.getAttribute(SESSION_NOMBRE);
        String vehiculosInfo  = (String) session.getAttribute(SESSION_VEHS);

        if (nombreCliente == null) {
            nombreCliente = "Cliente";
            vehiculosInfo = "Sin vehículos registrados";
            try {
                if (authentication != null) {
                    Usuario usuario = usuarioService
                        .buscarPorEmail(authentication.getName()).orElse(null);
                    if (usuario != null) {
                        nombreCliente = usuario.getNombre();
                        List<Vehiculo> vehiculos =
                            vehiculoRepository.findByUsuarioAndActivoTrue(usuario);
                        if (!vehiculos.isEmpty()) {
                            vehiculosInfo = vehiculos.stream()
                                .map(v -> v.getMarca() + " " + v.getModelo()
                                        + " " + v.getAnio() + " (placa " + v.getPlaca() + ")")
                                .collect(Collectors.joining(", "));
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Chat: error obteniendo datos del usuario — {}", e.getMessage());
            }
            session.setAttribute(SESSION_NOMBRE, nombreCliente);
            session.setAttribute(SESSION_VEHS,   vehiculosInfo);
        }

        // Historial de la conversación (guardado en sesión HTTP)
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> historial =
            (List<Map<String, Object>>) session.getAttribute(SESSION_HISTORY);
        if (historial == null) historial = new ArrayList<>();

        // Llamar a Gemini
        String respuesta = geminiService.responder(mensaje, historial, nombreCliente, vehiculosInfo);

        // Actualizar historial (máximo 10 intercambios = 20 mensajes)
        Map<String, Object> userMsg = new LinkedHashMap<>();
        userMsg.put("role", "user");
        userMsg.put("parts", List.of(Map.of("text", mensaje)));
        historial.add(userMsg);

        Map<String, Object> modelMsg = new LinkedHashMap<>();
        modelMsg.put("role", "model");
        modelMsg.put("parts", List.of(Map.of("text", respuesta)));
        historial.add(modelMsg);

        if (historial.size() > 20) {
            historial = new ArrayList<>(historial.subList(historial.size() - 20, historial.size()));
        }
        session.setAttribute(SESSION_HISTORY, historial);

        return ResponseEntity.ok(Map.of("respuesta", respuesta));
    }

    // ── Reiniciar conversación ─────────────────────────────────────────────
    @PostMapping("/reset")
    public ResponseEntity<Void> reset(HttpSession session) {
        session.removeAttribute(SESSION_HISTORY);
        return ResponseEntity.ok().build();
    }
}
