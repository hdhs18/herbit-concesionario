package com.autoconcesionario.service;

import com.autoconcesionario.entity.Vehiculo;
import com.autoconcesionario.repository.VehiculoRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class VehiculoService {

    private final VehiculoRepository vehiculoRepository;

    public VehiculoService(VehiculoRepository vehiculoRepository) {
        this.vehiculoRepository = vehiculoRepository;
    }

    public List<Vehiculo> obtenerVehiculosDeUsuario(Long usuarioId) {
        return vehiculoRepository.findByUsuarioIdAndActivoTrue(usuarioId);
    }

    public Vehiculo guardar(Vehiculo vehiculo) {
        return vehiculoRepository.save(vehiculo);
    }

    public Optional<Vehiculo> buscarPorId(Long id) {
        return vehiculoRepository.findById(id);
    }

    public boolean existePlaca(String placa) {
        return vehiculoRepository.existsByPlaca(placa);
    }

    public void eliminar(Long id) {
        vehiculoRepository.findById(id).ifPresent(v -> {
            v.setActivo(false);
            vehiculoRepository.save(v);
        });
    }
}