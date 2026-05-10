package com.autoconcesionario.service;

import com.autoconcesionario.entity.Cita;
import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.repository.CitaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CitaService {

    private final CitaRepository citaRepository;
    private final NotificacionEmailService emailService;

    public Cita guardar(Cita cita) {
        Cita guardada = citaRepository.save(cita);
        try {
            emailService.enviarConfirmacionCita(guardada);
        } catch (Exception ignored) {}
        return guardada;
    }

    public List<Cita> listarPorUsuario(Usuario usuario) {
        return citaRepository.findByUsuarioOrderByFechaDesc(usuario);
    }

    public List<Cita> listarTodas() {
        return citaRepository.findAllOrderByFechaDesc();
    }

    public List<Cita> listarPendientes() {
        return citaRepository.findByEstadoOrderByFechaAsc("PENDIENTE");
    }

    public Optional<Cita> buscarPorId(Long id) {
        return citaRepository.findById(id);
    }

    public Cita cambiarEstado(Long id, String nuevoEstado, String observacion) {
        Cita cita = citaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));
        cita.setEstado(nuevoEstado);
        if (observacion != null && !observacion.isBlank()) {
            cita.setObservacionAdmin(observacion);
        }
        Cita actualizada = citaRepository.save(cita);
        try {
            emailService.enviarActualizacionCita(actualizada);
        } catch (Exception ignored) {}
        return actualizada;
    }

    public long contarPendientes() {
        return citaRepository.countByEstado("PENDIENTE");
    }

    public List<Cita> listarDelDia() {
        return citaRepository.findByFechaAndEstadoNot(LocalDate.now(), "CANCELADA");
    }
}
