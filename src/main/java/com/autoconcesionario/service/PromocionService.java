package com.autoconcesionario.service;

import com.autoconcesionario.entity.Promocion;
import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.repository.PromocionRepository;
import com.autoconcesionario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PromocionService {

    private final PromocionRepository promocionRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacionEmailService emailService;

    public Promocion guardar(Promocion promocion) {
        return promocionRepository.save(promocion);
    }

    public List<Promocion> listarTodas() {
        return promocionRepository.findByActivaTrueOrderByFechaCreacionDesc();
    }

    public List<Promocion> listarVigentes() {
        return promocionRepository.findVigentes(LocalDate.now());
    }

    public Optional<Promocion> buscarPorId(Long id) {
        return promocionRepository.findById(id);
    }

    public void desactivar(Long id) {
        promocionRepository.findById(id).ifPresent(p -> {
            p.setActiva(false);
            promocionRepository.save(p);
        });
    }

    public int enviarPromocion(Long id) {
        Promocion promo = promocionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Promoción no encontrada"));

        List<Usuario> destinatarios = obtenerDestinatarios(promo);
        int enviados = 0;

        for (Usuario usuario : destinatarios) {
            try {
                emailService.enviarPromocion(usuario, promo);
                enviados++;
            } catch (Exception e) {
                log.warn("No se pudo enviar promo a {}: {}", usuario.getEmail(), e.getMessage());
            }
        }

        promo.setEnviada(true);
        promo.setFechaEnvio(LocalDateTime.now());
        promo.setTotalEnviados(enviados);
        promocionRepository.save(promo);
        return enviados;
    }

    private List<Usuario> obtenerDestinatarios(Promocion promo) {
        List<Usuario> todos = usuarioRepository.findAll().stream()
                .filter(u -> Boolean.TRUE.equals(u.getActivo()) && "CLIENTE".equals(u.getRol()))
                .collect(Collectors.toList());

        if ("TODOS".equals(promo.getDestinatarios())) {
            return todos;
        }
        // Filtrado avanzado por marca o ciudad se haría con join a vehículos
        return todos;
    }
}
