package com.autoconcesionario.service;

import com.autoconcesionario.entity.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificacionEmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String remitente;

    @Value("${app.nombre:Herbit Concesionario}")
    private String appNombre;

    // ── colores de marca Herbit ──────────────────
    private static final String C_DARK  = "#0D1635";
    private static final String C_BLUE  = "#1A6FD9";
    private static final String C_GREEN = "#27B357";
    private static final String C_AMBER = "#f4a261";

    // ──────────────────────────────────────────────
    // ENCABEZADO COMÚN
    // ──────────────────────────────────────────────
    private String header(String titulo) {
        return """
               <div style="background:linear-gradient(135deg,%s,%s);padding:24px 28px;border-radius:12px 12px 0 0;display:flex;align-items:center;gap:14px">
                 <svg width="32" height="32" viewBox="0 0 32 32">
                   <rect x="0"  y="8"  width="6" height="24" rx="2" fill="%s"/>
                   <rect x="8"  y="16" width="6" height="16" rx="2" fill="%s"/>
                   <rect x="16" y="4"  width="6" height="28" rx="2" fill="%s"/>
                   <rect x="24" y="12" width="6" height="20" rx="2" fill="%s"/>
                 </svg>
                 <div>
                   <h2 style="color:white;margin:0;font-size:18px">%s</h2>
                   <p style="color:rgba(255,255,255,.75);margin:2px 0 0;font-size:13px">%s</p>
                 </div>
               </div>
               """.formatted(C_DARK, "#1A3A6B",
                             C_BLUE, C_BLUE, C_GREEN, C_GREEN,
                             appNombre, titulo);
    }

    private String wrap(String headerHtml, String bodyHtml) {
        return """
               <div style="font-family:'Segoe UI',Arial,sans-serif;max-width:600px;margin:auto;border-radius:12px;overflow:hidden;box-shadow:0 4px 16px rgba(0,0,0,.12)">
                 %s
                 <div style="background:#f9f9f9;padding:32px;border:1px solid #e8e8e8;border-top:none;border-radius:0 0 12px 12px">
                   %s
                   <hr style="border:none;border-top:1px solid #eee;margin:24px 0">
                   <p style="color:#aaa;font-size:11px;text-align:center">%s · Gestión de Vehículos</p>
                 </div>
               </div>
               """.formatted(headerHtml, bodyHtml, appNombre);
    }

    // ──────────────────────────────────────────────
    // CITAS
    // ──────────────────────────────────────────────

    public void enviarConfirmacionCita(Cita cita) {
        String asunto = appNombre + " — Tu cita fue registrada";
        String vehiculoFila = cita.getVehiculo() != null
                ? "<tr style=\"background:#f0f4ff\"><td style=\"padding:8px;color:#666\">Vehículo:</td>"
                  + "<td style=\"padding:8px;font-weight:bold\">" + cita.getVehiculo().getNombreCompleto() + "</td></tr>"
                : "";
        String body = """
                <p>Hola <strong>%s</strong>,</p>
                <p>Tu cita ha sido registrada exitosamente. Aquí los detalles:</p>
                <table style="width:100%%;border-collapse:collapse;margin:16px 0;font-size:14px">
                  <tr><td style="padding:8px;color:#666">Tipo:</td><td style="padding:8px;font-weight:bold">%s</td></tr>
                  <tr style="background:#f0f4ff"><td style="padding:8px;color:#666">Fecha:</td><td style="padding:8px;font-weight:bold">%s</td></tr>
                  <tr><td style="padding:8px;color:#666">Hora:</td><td style="padding:8px;font-weight:bold">%s</td></tr>
                  %s
                </table>
                <p style="background:%s;color:white;display:inline-block;padding:6px 14px;border-radius:6px;font-weight:bold">Estado: %s</p>
                <p style="color:#888;font-size:13px;margin-top:16px">Te notificaremos cuando el concesionario confirme tu cita.</p>
                """.formatted(
                        cita.getUsuario().getNombre(),
                        cita.getTipoTexto(),
                        cita.getFecha(), cita.getHora(),
                        vehiculoFila,
                        C_BLUE, cita.getEstado());
        enviar(cita.getUsuario().getEmail(), asunto, wrap(header("📅 Confirmación de Cita"), body));
    }

    public void enviarActualizacionCita(Cita cita) {
        String estadoTexto = switch (cita.getEstado()) {
            case "CONFIRMADA" -> "✅ Tu cita ha sido CONFIRMADA";
            case "CANCELADA"  -> "❌ Tu cita ha sido CANCELADA";
            case "COMPLETADA" -> "✔️ Tu cita fue COMPLETADA";
            default           -> "Tu cita fue actualizada";
        };
        String color = switch (cita.getEstado()) {
            case "CONFIRMADA" -> C_GREEN;
            case "CANCELADA"  -> C_BLUE;
            default           -> C_DARK;
        };
        String asunto = appNombre + " — " + estadoTexto;
        String observacion = cita.getObservacionAdmin() != null && !cita.getObservacionAdmin().isBlank()
                ? "<div style=\"background:white;border-left:4px solid " + C_GREEN + ";padding:14px;margin-top:16px;border-radius:0 8px 8px 0\">"
                  + "<p style=\"color:#666;font-size:12px;margin:0 0 6px\">Mensaje del concesionario:</p>"
                  + "<p style=\"margin:0\">" + cita.getObservacionAdmin() + "</p></div>"
                : "";
        String body = """
                <p>Hola <strong>%s</strong>,</p>
                <h3 style="color:%s">%s</h3>
                <p><strong>Cita:</strong> %s el %s a las %s</p>
                %s
                """.formatted(
                        cita.getUsuario().getNombre(),
                        color, estadoTexto,
                        cita.getTipoTexto(), cita.getFecha(), cita.getHora(),
                        observacion);
        enviar(cita.getUsuario().getEmail(), asunto, wrap(header("🗓️ Actualización de Cita"), body));
    }

    // ──────────────────────────────────────────────
    // CONSULTAS
    // ──────────────────────────────────────────────

    public void enviarRespuestaConsulta(Consulta consulta) {
        String asunto = appNombre + " — Respuesta a tu consulta: " + consulta.getAsunto();
        String body = """
                <p>Hola <strong>%s</strong>,</p>
                <p>Hemos respondido tu consulta:</p>
                <div style="background:white;border-left:4px solid %s;padding:16px;margin:16px 0;border-radius:0 8px 8px 0">
                  <p style="color:#666;font-size:12px;margin:0 0 6px">Tu pregunta:</p>
                  <p style="margin:0"><em>%s</em></p>
                </div>
                <div style="background:white;border-left:4px solid %s;padding:16px;margin:16px 0;border-radius:0 8px 8px 0">
                  <p style="color:#666;font-size:12px;margin:0 0 6px">Nuestra respuesta:</p>
                  <p style="margin:0">%s</p>
                </div>
                """.formatted(
                        consulta.getUsuario().getNombre(),
                        C_BLUE, consulta.getMensaje(),
                        C_GREEN, consulta.getRespuesta());
        enviar(consulta.getUsuario().getEmail(), asunto, wrap(header("💬 Respuesta a tu Consulta"), body));
    }

    // ──────────────────────────────────────────────
    // RECORDATORIOS DE DOCUMENTOS
    // ──────────────────────────────────────────────

    public void enviarRecordatorioDocumento(DocumentoVehiculo doc) {
        long dias = doc.getDiasParaVencer();
        String estado = dias < 0 ? "VENCIDO" : "vence en " + dias + " días";
        String color  = dias < 0 ? C_BLUE : dias <= 15 ? C_AMBER : C_GREEN;
        String asunto = appNombre + " — ⚠️ " + doc.getTipoTexto() + " " + estado;
        String body = """
                <p>Hola <strong>%s</strong>,</p>
                <div style="background:%s;color:white;padding:18px;border-radius:10px;text-align:center;font-size:17px;font-weight:bold;margin:20px 0;letter-spacing:.5px">
                  %s — %s
                </div>
                <table style="width:100%%;border-collapse:collapse;font-size:14px">
                  <tr><td style="padding:10px;color:#666">Vehículo:</td><td style="padding:10px;font-weight:bold">%s</td></tr>
                  <tr style="background:#f0f4ff"><td style="padding:10px;color:#666">Vencimiento:</td><td style="padding:10px;font-weight:bold">%s</td></tr>
                </table>
                <p style="margin-top:24px">Te recomendamos renovarlo lo antes posible para evitar multas y estar protegido en la vía.</p>
                <p style="color:#888;font-size:13px">¿Necesitas ayuda? Agenda una cita en nuestro concesionario.</p>
                """.formatted(
                        doc.getVehiculo().getUsuario().getNombre(),
                        color,
                        doc.getTipoTexto().toUpperCase(), estado.toUpperCase(),
                        doc.getVehiculo().getNombreCompleto(),
                        doc.getFechaVencimiento());
        enviar(doc.getVehiculo().getUsuario().getEmail(), asunto,
               wrap(header("⚠️ Alerta de Documento"), body));
    }

    // ──────────────────────────────────────────────
    // RECORDATORIO MANTENIMIENTO
    // ──────────────────────────────────────────────

    public void enviarRecordatorioMantenimiento(Mantenimiento m) {
        String asunto = appNombre + " — 🔧 Es hora de llevar tu vehículo al taller";
        String fechaFila = m.getFechaProximoServicio() != null
                ? "<tr><td style=\"padding:10px;color:#666\">Fecha estimada:</td>"
                  + "<td style=\"padding:10px;font-weight:bold\">" + m.getFechaProximoServicio() + "</td></tr>"
                : "";
        String body = """
                <p>Hola <strong>%s</strong>,</p>
                <p>Tu vehículo <strong>%s</strong> está próximo a su servicio de mantenimiento.</p>
                <table style="width:100%%;border-collapse:collapse;font-size:14px;margin:16px 0">
                  <tr><td style="padding:10px;color:#666">Último servicio:</td>
                      <td style="padding:10px;font-weight:bold">%s (%,d km)</td></tr>
                  <tr style="background:#f0f4ff">
                      <td style="padding:10px;color:#666">Próximo servicio:</td>
                      <td style="padding:10px;font-weight:bold;color:%s">%s km</td></tr>
                  %s
                </table>
                <p>Agenda tu cita en nuestro concesionario y mantén tu vehículo en perfectas condiciones. 🚗</p>
                """.formatted(
                        m.getVehiculo().getUsuario().getNombre(),
                        m.getVehiculo().getNombreCompleto(),
                        m.getFechaUltimoServicio(), m.getKmUltimoServicio(),
                        C_BLUE, m.getKmProximoServicio(),
                        fechaFila);
        enviar(m.getVehiculo().getUsuario().getEmail(), asunto,
               wrap(header("🔧 Recordatorio de Mantenimiento"), body));
    }

    // ──────────────────────────────────────────────
    // PROMOCIONES
    // ──────────────────────────────────────────────

    public void enviarPromocion(Usuario usuario, com.autoconcesionario.entity.Promocion promo) {
        String asunto = appNombre + " — 🎉 " + promo.getTitulo();
        // Encabezado especial verde para promociones
        String headerPromo = """
               <div style="background:linear-gradient(135deg,%s,%s);padding:24px 28px;border-radius:12px 12px 0 0">
                 <p style="color:rgba(255,255,255,.8);margin:0 0 4px;font-size:12px;text-transform:uppercase;letter-spacing:1px">%s · %s</p>
                 <h2 style="color:white;margin:0;font-size:20px">🎉 %s</h2>
               </div>
               """.formatted(C_GREEN, "#1a5c3a",
                             appNombre, promo.getTipoTexto(),
                             promo.getTitulo());
        String body = """
                <p>Hola <strong>%s</strong>,</p>
                <p>Tenemos una promoción especial para ti:</p>
                <div style="background:white;padding:22px;border-radius:10px;border:1px solid #e0e0e0;margin:16px 0;line-height:1.6">
                  %s
                </div>
                <p style="background:#f0f4ff;padding:10px 14px;border-radius:8px;font-size:13px;color:#555">
                  📅 Válida del <strong>%s</strong> al <strong>%s</strong>. Visítanos o comunícate con nosotros.
                </p>
                <p style="color:#bbb;font-size:11px;margin-top:16px">Si no deseas recibir estas notificaciones, comunícate con el concesionario.</p>
                """.formatted(
                        usuario.getNombre(),
                        promo.getDescripcion().replace("\n", "<br>"),
                        promo.getFechaInicio(), promo.getFechaFin());
        enviar(usuario.getEmail(), asunto, wrap(headerPromo, body));
    }

    // ──────────────────────────────────────────────
    // MÉTODO BASE
    // ──────────────────────────────────────────────

    private void enviar(String destino, String asunto, String htmlCuerpo) {
        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
            helper.setFrom(remitente);
            helper.setTo(destino);
            helper.setSubject(asunto);
            helper.setText(htmlCuerpo, true);
            mailSender.send(mensaje);
            log.info("Email enviado a {} — {}", destino, asunto);
        } catch (Exception e) {
            log.error("Error enviando email a {}: {}", destino, e.getMessage());
            throw new RuntimeException(e);
        }
    }
}
