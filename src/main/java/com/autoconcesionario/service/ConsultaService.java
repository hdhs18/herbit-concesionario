package com.autoconcesionario.service;

import com.autoconcesionario.entity.Consulta;
import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.repository.ConsultaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ConsultaService {

    private final ConsultaRepository consultaRepository;
    private final NotificacionEmailService emailService;

    public Consulta guardar(Consulta consulta) {
        return consultaRepository.save(consulta);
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
