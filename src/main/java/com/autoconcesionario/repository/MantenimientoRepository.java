package com.autoconcesionario.repository;

import com.autoconcesionario.entity.Mantenimiento;
import com.autoconcesionario.entity.Vehiculo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface MantenimientoRepository extends JpaRepository<Mantenimiento, Long> {

    List<Mantenimiento> findByVehiculoOrderByFechaUltimoServicioDesc(Vehiculo vehiculo);

    Optional<Mantenimiento> findTopByVehiculoOrderByFechaUltimoServicioDesc(Vehiculo vehiculo);

    // Vehículos con próximo servicio en los próximos N días
    @Query("SELECT m FROM Mantenimiento m WHERE m.fechaProximoServicio IS NOT NULL " +
           "AND m.fechaProximoServicio BETWEEN :hoy AND :limite " +
           "AND m.id IN (SELECT MAX(m2.id) FROM Mantenimiento m2 GROUP BY m2.vehiculo)")
    List<Mantenimiento> findProximosVencer(@Param("hoy") LocalDate hoy, @Param("limite") LocalDate limite);
}
