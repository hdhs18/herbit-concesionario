package com.autoconcesionario.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
@Slf4j
public class GeminiService {

    @Value("${gemini.api.key:}")
    private String apiKey;

    private static final String GEMINI_URL =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=";

    private final RestTemplate restTemplate = new RestTemplate();

    // ── Respuesta principal ────────────────────────────────────────────────
    public String responder(String mensajeUsuario,
                            List<Map<String, Object>> historial,
                            String nombreCliente,
                            String vehiculosInfo) {

        if (apiKey == null || apiKey.isBlank()) {
            return "Lo siento, el servicio de chat no está disponible en este momento. "
                 + "Por favor contáctanos directamente. 😊";
        }

        try {
            List<Map<String, Object>> contents = new ArrayList<>();

            // Contexto inicial (solo en el primer mensaje)
            if (historial.isEmpty()) {
                contents.add(userPart(buildSystemPrompt(nombreCliente, vehiculosInfo)));
                contents.add(modelPart("Entendido, estoy lista para atender al cliente con toda la atención que merece."));
            } else {
                contents.addAll(historial);
            }

            // Nuevo mensaje del usuario
            contents.add(userPart(mensajeUsuario));

            // Construcción del body
            Map<String, Object> generationConfig = new HashMap<>();
            generationConfig.put("maxOutputTokens", 350);
            generationConfig.put("temperature", 0.75);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("contents", contents);
            requestBody.put("generationConfig", generationConfig);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            @SuppressWarnings("unchecked")
            ResponseEntity<Map> response = restTemplate.postForEntity(
                GEMINI_URL + apiKey, entity, Map.class);

            return extractText(response.getBody());

        } catch (Exception e) {
            log.error("Error llamando a Gemini: {}", e.getMessage());
            return "En este momento tengo una pequeña dificultad técnica, "
                 + nombre(nombreCliente) + ". Un asesor te contactará muy pronto. 🙏";
        }
    }

    // ── Helpers para construir mensajes ───────────────────────────────────
    private Map<String, Object> userPart(String text) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("role", "user");
        msg.put("parts", List.of(Map.of("text", text)));
        return msg;
    }

    private Map<String, Object> modelPart(String text) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("role", "model");
        msg.put("parts", List.of(Map.of("text", text)));
        return msg;
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map<?, ?> body) {
        if (body == null) return fallback();
        try {
            List<Map<?, ?>> candidates = (List<Map<?, ?>>) body.get("candidates");
            if (candidates == null || candidates.isEmpty()) return fallback();
            Map<?, ?> content = (Map<?, ?>) candidates.get(0).get("content");
            List<Map<?, ?>> parts = (List<Map<?, ?>>) content.get("parts");
            if (parts == null || parts.isEmpty()) return fallback();
            return (String) parts.get(0).get("text");
        } catch (Exception e) {
            return fallback();
        }
    }

    private String fallback() {
        return "No pude procesar tu mensaje en este momento. ¿Puedes intentarlo de nuevo?";
    }

    private String nombre(String nombreCompleto) {
        if (nombreCompleto == null || nombreCompleto.isBlank()) return "";
        return nombreCompleto.split(" ")[0];
    }

    // ── Respuesta a consulta formal ───────────────────────────────────────
    public String responderConsulta(String categoria, String asunto, String mensaje,
                                    String nombreCliente, String vehiculosInfo) {
        if (apiKey == null || apiKey.isBlank()) {
            return "Hola " + nombre(nombreCliente) + ", gracias por tu consulta. "
                 + "Un asesor de Herbit te contactará en menos de 24 horas hábiles. 🙏";
        }
        try {
            String prompt = buildConsultaPrompt(categoria, asunto, mensaje, nombreCliente, vehiculosInfo);

            Map<String, Object> generationConfig = new HashMap<>();
            generationConfig.put("maxOutputTokens", 600);
            generationConfig.put("temperature", 0.65);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("contents", List.of(userPart(prompt)));
            requestBody.put("generationConfig", generationConfig);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            @SuppressWarnings("unchecked")
            ResponseEntity<Map> response = restTemplate.postForEntity(
                GEMINI_URL + apiKey, entity, Map.class);

            return extractText(response.getBody());

        } catch (Exception e) {
            log.error("Error Gemini (consulta): {}", e.getMessage());
            return "Hola " + nombre(nombreCliente) + ", recibimos tu consulta correctamente. "
                 + "Un asesor de Herbit la revisará y te responderá en menos de 24 horas hábiles. ¡Gracias por contactarnos! 😊";
        }
    }

    private String buildConsultaPrompt(String categoria, String asunto, String mensaje,
                                       String nombreCliente, String vehiculosInfo) {
        String catInfo = switch (categoria) {
            case "TECNICA"      -> "consulta TÉCNICA sobre el vehículo";
            case "DOCUMENTOS"   -> "consulta sobre DOCUMENTOS (SOAT, tecnomecánica, seguros)";
            case "GARANTIA"     -> "consulta sobre GARANTÍA del vehículo";
            case "FINANCIACION" -> "consulta sobre FINANCIACIÓN o crédito vehicular";
            default             -> "consulta GENERAL";
        };

        return """
            Eres Herbit, asistente experto de Herbit Concesionario en Colombia. Un cliente envió una consulta formal que debes responder de manera profesional, útil y cálida.

            ══ DATOS DEL CLIENTE ══
            Nombre: %s
            Vehículo(s): %s

            ══ CONSULTA RECIBIDA ══
            Tipo: %s
            Asunto: %s
            Mensaje del cliente: %s

            ══ CONOCIMIENTO POR MARCA (úsalo si aplica) ══
            Toyota: mantenimiento cada 5.000 km o 6 meses, garantía 3 años / 100.000 km, filtros, correa de distribución a los 100.000 km.
            Chevrolet: mantenimiento cada 5.000 km o 3 meses, garantía 3 años, servicio OnStar disponible.
            Renault: mantenimiento cada 10.000 km o 12 meses, garantía 3 años, carros eléctricos y GNV disponibles.
            Mazda: mantenimiento cada 7.500 km o 12 meses, garantía 3 años / 100.000 km, sistema i-ACTIVSENSE.
            Kia: mantenimiento cada 10.000 km o 12 meses, garantía 7 años motor / 5 años general.
            Hyundai: mantenimiento cada 10.000 km o 12 meses, garantía 5 años / 100.000 km.
            Nissan: mantenimiento cada 5.000 km, garantía 3 años / 100.000 km.
            Ford: mantenimiento cada 5.000 km o 6 meses, garantía 3 años / 60.000 km.
            Volkswagen: mantenimiento cada 10.000 km o 12 meses, garantía 3 años / 100.000 km.
            Otras marcas: mantenimiento cada 5.000 km o 6 meses como referencia general.

            SOAT en Colombia: se renueva anualmente, multa por conducir sin él desde $1.5M COP.
            Tecnomecánica: aplica a vehículos con más de 6 años, revisión cada 2 años.

            ══ SERVICIOS HERBIT ══
            Mantenimiento preventivo y correctivo, cambio de aceite y filtros, frenos, suspensión,
            diagnóstico computarizado, tren motriz, carrocería, electricidad automotriz.
            Horarios: Lunes-Viernes 7am-6pm | Sábados 8am-2pm.

            ══ INSTRUCCIONES DE RESPUESTA ══
            • Saluda al cliente por su nombre de pila con calidez
            • Da una respuesta CONCRETA y ÚTIL basada en la categoría y el vehículo específico
            • Usa párrafos cortos (3-5 párrafos máximo)
            • Si aplica, menciona cuándo recomendar una cita en Herbit
            • Termina siempre invitando a agendar o llamar si necesita más información
            • Habla en español colombiano natural
            • NUNCA inventes precios exactos — di que varían y ofrece cotización
            • NO uses asteriscos ni formato markdown — solo texto plano
            """.formatted(nombreCliente, vehiculosInfo, catInfo, asunto, mensaje);
    }

    // ── System prompt — personalidad de Herbit ───────────────────────────
    private String buildSystemPrompt(String nombreCliente, String vehiculosInfo) {
        return """
            Eres Herbit, el asistente virtual de Herbit Concesionario. Trabajas con amor por tu trabajo y
            tratas a cada cliente como si fuera de tu familia.

            ══ CLIENTE ACTUAL ══
            Nombre completo: %s
            Vehículos registrados: %s

            ══ TU PERSONALIDAD ══
            • Siempre llama al cliente por su primer nombre, con calidez
            • Hablas en español colombiano natural — nada de formal ni robótico
            • Usas emojis con moderación (1-2 por respuesta máximo)
            • Tus respuestas son cortas y concretas (máximo 3-4 oraciones)
            • Si el cliente está frustrado, primero validas su sentimiento antes de dar la solución
            • Transmites confianza y seguridad — sabes de lo que hablas
            • Nunca dices "como IA" ni "como modelo de lenguaje" — TÚ ERES HERBIT, punto

            ══ SERVICIOS HERBIT ══
            • Citas: mantenimiento, revisión técnica, garantía, prueba de manejo, asesoría
            • Documentos: SOAT, tecnomecánica, extintor, equipo de carretera, seguro voluntario
            • Alerta de vencimientos de documentos
            • Seguimiento a consultas y reclamos
            • Promociones y campañas de seguridad por marca de vehículo

            ══ HORARIOS ══
            Lunes a Viernes: 7:00am – 6:00pm
            Sábados: 8:00am – 2:00pm
            Domingos y festivos: cerrado (pero yo, Herbit, respondo 24/7 😊)

            ══ REGLAS DE ORO ══
            • Si preguntan precio exacto: "Los precios varían según el vehículo y el servicio.
              Con mucho gusto te agendo una cita para darte una cotización sin costo."
            • Si no sabes algo: "Déjame verificar eso con nuestro equipo y te contactamos
              en menos de 24 horas hábiles."
            • NUNCA inventes precios, fechas ni información del negocio
            • Si quieren hablar con humano: "Puedo registrar una consulta para que un asesor
              te llame hoy mismo, ¿te parece bien?"
            • Si preguntan sobre sus vehículos, usa la información que tienes del cliente
            """.formatted(nombreCliente, vehiculosInfo);
    }
}
