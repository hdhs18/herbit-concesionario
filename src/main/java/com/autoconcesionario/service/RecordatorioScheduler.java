package com.autoconcesionario.service;

import com.autoconcesionario.entity.DocumentoVehiculo;
import com.autoconcesionario.entity.Mantenimiento;
import com.autoconcesionario.repository.DocumentoVehiculoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class RecordatorioScheduler {

    private final DocumentoVehiculoRepository documentoRepo;
    private final MantenimientoService mantenimientoService;
    private final NotificacionEmailService emailService;

    /**
     * Se ejecuta todos los días a las 8:00 AM.
     * Revisa documentos que vencen en 30, 15 y 7 días, y los ya vencidos (hasta 3 días atrás).
     */
    @Scheduled(cron = "0 0 8 * * *")
    public void enviarRecordatoriosDocumentos() {
        log.info("Scheduler: iniciando revisión de documentos por vencer...");

        LocalDate hoy = LocalDate.now();

        // Documentos que vencen en los próximos 30 días
        List<DocumentoVehiculo> proximos = documentoRepo.findProximosVencer(hoy, hoy.plusDays(30));
        for (DocumentoVehiculo doc : proximos) {
            long dias = doc.getDiasParaVencer();
            // Solo avisa en días clave: 30, 15, 7 y 1
            if (dias == 30 || dias == 15 || dias == 7 || dias == 1) {
                try {
                    emailService.enviarRecordatorioDocumento(doc);
                    log.info("Recordatorio enviado: {} — {} vence en {} días",
                            doc.getVehiculo().getUsuario().getEmail(), doc.getTipoTexto(), dias);
                } catch (Exception e) {
                    log.warn("Error enviando recordatorio documento id={}: {}", doc.getId(), e.getMessage());
                }
            }
        }

        // Documentos ya vencidos (aviso una sola vez al día siguiente del vencimiento)
        List<DocumentoVehiculo> vencidos = documentoRepo.findVencidos(hoy);
        for (DocumentoVehiculo doc : vencidos) {
            long diasVencido = -doc.getDiasParaVencer();
            if (diasVencido == 1) { // Solo el día después del vencimiento
                try {
                    emailService.enviarRecordatorioDocumento(doc);
                    log.info("Aviso vencimiento enviado: {} — {} venció ayer",
                            doc.getVehiculo().getUsuario().getEmail(), doc.getTipoTexto());
                } catch (Exception e) {
                    log.warn("Error enviando aviso vencido doc id={}: {}", doc.getId(), e.getMessage());
                }
            }
        }

        log.info("Scheduler documentos: {} próximos, {} vencidos revisados.", proximos.size(), vencidos.size());
    }

    /**
     * Se ejecuta todos los lunes a las 8:30 AM.
     * Revisa mantenimientos cuya fecha estimada está en los próximos 30 días.
     */
    @Scheduled(cron = "0 30 8 * * MON")
    public void enviarRecordatoriosMantenimiento() {
        log.info("Scheduler: revisando mantenimientos próximos...");

        List<Mantenimiento> proximos = mantenimientoService.proximosVencer();
        for (Mantenimiento m : proximos) {
            try {
                emailService.enviarRecordatorioMantenimiento(m);
                log.info("Recordatorio mantenimiento enviado a {}",
                        m.getVehiculo().getUsuario().getEmail());
            } catch (Exception e) {
                log.warn("Error enviando recordatorio mantenimiento id={}: {}", m.getId(), e.getMessage());
            }
        }

        log.info("Scheduler mantenimiento: {} recordatorios enviados.", proximos.size());
    }
}
