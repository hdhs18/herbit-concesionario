package com.autoconcesionario.service;

import com.autoconcesionario.entity.Consulta;
import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.entity.Vehiculo;
import com.autoconcesionario.repository.ConsultaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConsultaService {

    private final ConsultaRepository consultaRepository;
    private final NotificacionEmailService emailService;
    private final GeminiService geminiService;

    /**
     * Guarda la consulta y genera respuesta inmediata de Sofía (IA).
     * @param consulta     la consulta del cliente
     * @param vehiculos    vehículos del cliente para dar contexto a la IA
     */
    public Consulta guardar(Consulta consulta, List<Vehiculo> vehiculos) {
        // 1. Guardar primero
        Consulta saved = consultaRepository.save(consulta);

        // 2. Generar respuesta IA en segundo plano (no bloquea si falla)
        try {
            String nombreCliente = consulta.getUsuario().getNombre();
            String vehiculosInfo = vehiculos.isEmpty()
                ? "Sin vehículos registrados"
                : vehiculos.stream()
                    .map(v -> v.getMarca() + " " + v.getModelo() + " " + v.getAnio()
                             + " (placa " + v.getPlaca() + ")")
                    .collect(Collectors.joining(", "));

            String respIA = geminiService.responderConsulta(
                saved.getCategoria(),
                saved.getAsunto(),
                saved.getMensaje(),
                nombreCliente,
                vehiculosInfo
            );

            saved.setRespuestaIA(respIA);
            saved.setEsRespuestaIA(true);
            saved = consultaRepository.save(saved);
            log.info("Consulta #{} respondida por Sofía IA", saved.getId());

        } catch (Exception e) {
            log.warn("No se pudo generar respuesta IA para consulta #{}: {}", saved.getId(), e.getMessage());
        }

        return saved;
    }

    /** Compatibilidad: guarda sin contexto de vehículos */
    public Consulta guardar(Consulta consulta) {
        return guardar(consulta, List.of());
    }

    public List<Consulta> listarPorUsuario(Usuario usuario) {
        return consultaRepository.findByUsuarioOrderByFechaCreacionDesc(usuario);
    }

    public List<Consulta> listarTodas() {
        return consultaRepository.findAllByOrderByFechaCreacionDesc();
    }

    public List<Consulta> listarAbiertas() {
        return consultaRepository.findByEstadoOrderByFechaCreacionAsc("ABIERTA");
    }

    public Optional<Consulta> buscarPorId(Long id) {
        return consultaRepository.findById(id);
    }

    public Consulta responder(Long id, String respuesta) {
        Consulta consulta = consultaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Consulta no encontrada"));
        consulta.setRespuesta(respuesta);
        consulta.setEstado("RESUELTA");
        consulta.setFechaRespuesta(LocalDateTime.now());
        Consulta resuelta = consultaRepository.save(consulta);
        try {
            emailService.enviarRespuestaConsulta(resuelta);
        } catch (Exception ignored) {}
        return resuelta;
    }

    public long contarAbiertas() {
        return consultaRepository.countByEstado("ABIERTA");
    }
}
