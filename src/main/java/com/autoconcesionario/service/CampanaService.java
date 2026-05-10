package com.autoconcesionario.service;

import com.autoconcesionario.entity.CampanaSeguridad;
import com.autoconcesionario.repository.CampanaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CampanaService {

    private final CampanaRepository campanaRepository;

    public CampanaSeguridad guardar(CampanaSeguridad campana) {
        return campanaRepository.save(campana);
    }

    public List<CampanaSeguridad> listarActivas() {
        return campanaRepository.findByActivaTrueOrderByFechaPublicacionDesc();
    }

    public List<CampanaSeguridad> listarTodas() {
        return campanaRepository.findAll();
    }

    public List<CampanaSeguridad> listarPorMarca(String marca) {
        return campanaRepository.findActivasPorMarca(marca);
    }

    public Optional<CampanaSeguridad> buscarPorId(Long id) {
        return campanaRepository.findById(id);
    }

    public void desactivar(Long id) {
        campanaRepository.findById(id).ifPresent(c -> {
            c.setActiva(false);
            campanaRepository.save(c);
        });
    }
}
