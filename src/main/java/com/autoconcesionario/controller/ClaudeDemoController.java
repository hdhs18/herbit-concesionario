package com.autoconcesionario.controller;

import com.autoconcesionario.service.ClaudeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Endpoint de demo para probar la integración con la Claude API (Fase 3 de la guía).
 * Requiere sesión autenticada, igual que el resto de la app.
 */
@RestController
@RequestMapping("/api/claude-demo")
@RequiredArgsConstructor
public class ClaudeDemoController {

    private final ClaudeService claudeService;

    @PostMapping
    public Map<String, String> preguntar(@RequestBody Map<String, String> body) {
        String pregunta = body.getOrDefault("pregunta", "").trim();
        if (pregunta.isBlank()) {
            return Map.of("error", "Falta 'pregunta'");
        }
        return Map.of("respuesta", claudeService.preguntar(pregunta));
    }
}
