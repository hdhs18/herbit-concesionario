package com.autoconcesionario.service;

import com.autoconcesionario.entity.Mantenimiento;
import com.autoconcesionario.entity.Vehiculo;
import com.autoconcesionario.repository.MantenimientoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MantenimientoService {

    private final MantenimientoRepository mantenimientoRepository;

    public Mantenimiento guardar(Mantenimiento mantenimiento) {
        return mantenimientoRepository.save(mantenimiento);
    }

    public List<Mantenimiento> listarPorVehiculo(Vehiculo vehiculo) {
        return mantenimientoRepository.findByVehiculoOrderByFechaUltimoServicioDesc(vehiculo);
    }

    public Optional<Mantenimiento> ultimoServicio(Vehiculo vehiculo) {
        return mantenimientoRepository.findTopByVehiculoOrderByFechaUltimoServicioDesc(vehiculo);
    }

    public Optional<Mantenimiento> buscarPorId(Long id) {
        return mantenimientoRepository.findById(id);
    }

    // Mantenimientos cuya fecha estimada vence en los próximos 30 días (para el scheduler)
    public List<Mantenimiento> proximosVencer() {
        LocalDate hoy = LocalDate.now();
        return mantenimientoRepository.findProximosVencer(hoy, hoy.plusDays(30));
    }
}
