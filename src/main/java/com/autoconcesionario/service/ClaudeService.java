package com.autoconcesionario.service;

import com.autoconcesionario.entity.DocumentoVehiculo;
import com.autoconcesionario.repository.DocumentoVehiculoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Ejemplo de integración con la Claude API (Anthropic) usando tool use: antes de
 * responder, Claude puede pedir datos reales de documentos por vencer y los ejecutamos
 * contra la base de datos de esta app. Es un servicio de aprendizaje aparte de
 * Herbit/GeminiService — no está conectado al chat de clientes.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ClaudeService {

    private final DocumentoVehiculoRepository documentoRepository;

    @Value("${anthropic.api.key:}")
    private String apiKey;

    @Value("${anthropic.model:claude-sonnet-5}")
    private String model;

    private static final String ANTHROPIC_URL = "https://api.anthropic.com/v1/messages";
    private static final String TOOL_DOCUMENTOS = "consultar_documentos_por_vencer";
    private static final int MAX_ITERACIONES_TOOL_USE = 5;

    private final RestTemplate restTemplate = new RestTemplate();

    public String preguntar(String pregunta) {
        if (apiKey == null || apiKey.isBlank()) {
            return "Demo de Claude no disponible: configura anthropic.api.key para probarlo " +
                   "(ver CLAUDE.md, sección Fase 3 / Claude API).";
        }

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(userMessage(pregunta));

        try {
            for (int i = 0; i < MAX_ITERACIONES_TOOL_USE; i++) {
                Map<String, Object> response = llamarClaude(messages);
                String stopReason = (String) response.get("stop_reason");
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> content = (List<Map<String, Object>>) response.get("content");

                if (!"tool_use".equals(stopReason)) {
                    return extraerTexto(content);
                }

                messages.add(Map.of("role", "assistant", "content", content));
                messages.add(Map.of("role", "user", "content", resolverHerramientas(content)));
            }
            return "No se pudo completar la respuesta tras varias herramientas — intenta reformular la pregunta.";
        } catch (Exception e) {
            log.error("Error llamando a Claude: {}", e.getMessage());
            return "Hubo un problema técnico consultando a Claude. Intenta de nuevo en un momento.";
        }
    }

    private List<Map<String, Object>> resolverHerramientas(List<Map<String, Object>> content) {
        List<Map<String, Object>> resultados = new ArrayList<>();
        for (Map<String, Object> bloque : content) {
            if ("tool_use".equals(bloque.get("type"))) {
                String toolUseId = (String) bloque.get("id");
                String nombre = (String) bloque.get("name");
                @SuppressWarnings("unchecked")
                Map<String, Object> input = (Map<String, Object>) bloque.get("input");
                resultados.add(Map.of(
                    "type", "tool_result",
                    "tool_use_id", toolUseId,
                    "content", ejecutarHerramienta(nombre, input)
                ));
            }
        }
        return resultados;
    }

    // ── Llamada HTTP a la Messages API ────────────────────────────────────
    private Map<String, Object> llamarClaude(List<Map<String, Object>> messages) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("max_tokens", 1024);
        body.put("system", buildSystemPrompt());
        body.put("messages", messages);
        body.put("tools", List.of(buildToolDocumentosPorVencer()));

        HttpHeaders headers = new HttpHeaders();
        headers.set("x-api-key", apiKey);
        headers.set("anthropic-version", "2023-06-01");
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        @SuppressWarnings("unchecked")
        ResponseEntity<Map> response = restTemplate.postForEntity(ANTHROPIC_URL, entity, Map.class);
        return response.getBody();
    }

    private String buildSystemPrompt() {
        return """
            Eres un asistente interno de Herbit Concesionario para el equipo administrativo.
            Responde en español colombiano, de forma breve y concreta.
            Usa la herramienta disponible cuando necesites datos reales de documentos de
            vehículos en vez de inventarlos.
            """;
    }

    private Map<String, Object> buildToolDocumentosPorVencer() {
        return Map.of(
            "name", TOOL_DOCUMENTOS,
            "description", "Consulta documentos de vehículos (SOAT, tecnomecánica, etc.) que " +
                "vencen en los próximos N días. Úsala siempre que te pregunten por vencimientos reales.",
            "input_schema", Map.of(
                "type", "object",
                "properties", Map.of(
                    "dias", Map.of("type", "integer", "description", "Ventana en días hacia adelante")
                ),
                "required", List.of("dias")
            )
        );
    }

    // ── Ejecución de herramientas ──────────────────────────────────────────
    String ejecutarHerramienta(String nombre, Map<String, Object> input) {
        if (TOOL_DOCUMENTOS.equals(nombre)) {
            int dias = ((Number) input.getOrDefault("dias", 30)).intValue();
            return formatearDocumentos(buscarDocumentosPorVencer(dias));
        }
        return "Herramienta desconocida: " + nombre;
    }

    List<DocumentoVehiculo> buscarDocumentosPorVencer(int dias) {
        LocalDate hoy = LocalDate.now();
        return documentoRepository.findProximosVencer(hoy, hoy.plusDays(dias));
    }

    String formatearDocumentos(List<DocumentoVehiculo> documentos) {
        if (documentos.isEmpty()) {
            return "No hay documentos por vencer en ese rango.";
        }
        return documentos.stream()
            .map(d -> "%s vence el %s (%s %s, placa %s)".formatted(
                d.getTipoTexto(), d.getFechaVencimiento(),
                d.getVehiculo().getMarca(), d.getVehiculo().getModelo(), d.getVehiculo().getPlaca()))
            .collect(Collectors.joining("\n"));
    }

    private Map<String, Object> userMessage(String texto) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("role", "user");
        msg.put("content", texto);
        return msg;
    }

    private String extraerTexto(List<Map<String, Object>> content) {
        if (content == null) return "No obtuve respuesta de Claude.";
        return content.stream()
            .filter(b -> "text".equals(b.get("type")))
            .map(b -> (String) b.get("text"))
            .collect(Collectors.joining("\n"));
    }
}
