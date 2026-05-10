package com.autoconcesionario.repository;

import com.autoconcesionario.entity.DocumentoVehiculo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface DocumentoVehiculoRepository extends JpaRepository<DocumentoVehiculo, Long> {
    List<DocumentoVehiculo> findByVehiculoId(Long vehiculoId);
    List<DocumentoVehiculo> findByFechaVencimientoBetween(LocalDate inicio, LocalDate fin);
    List<DocumentoVehiculo> findByVehiculoUsuarioIdAndActivoTrue(Long usuarioId);

    // Documentos próximos a vencer en toda la base de clientes (para el admin y el scheduler)
    @org.springframework.data.jpa.repository.Query(
        "SELECT d FROM DocumentoVehiculo d WHERE d.activo = true " +
        "AND d.fechaVencimiento BETWEEN :hoy AND :limite " +
        "ORDER BY d.fechaVencimiento ASC")
    List<DocumentoVehiculo> findProximosVencer(
        @org.springframework.data.repository.query.Param("hoy") LocalDate hoy,
        @org.springframework.data.repository.query.Param("limite") LocalDate limite);

    // Documentos ya vencidos
    @org.springframework.data.jpa.repository.Query(
        "SELECT d FROM DocumentoVehiculo d WHERE d.activo = true AND d.fechaVencimiento < :hoy")
    List<DocumentoVehiculo> findVencidos(
        @org.springframework.data.repository.query.Param("hoy") LocalDate hoy);
}