package com.autoconcesionario.repository;

import com.autoconcesionario.entity.CampanaSeguridad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CampanaRepository extends JpaRepository<CampanaSeguridad, Long> {

    List<CampanaSeguridad> findByActivaTrueOrderByFechaPublicacionDesc();

    // Campañas relevantes para una marca específica (de la marca o generales)
    @Query("SELECT c FROM CampanaSeguridad c WHERE c.activa = true " +
           "AND (c.marcaAfectada IS NULL OR c.marcaAfectada = '' OR UPPER(c.marcaAfectada) = UPPER(:marca)) " +
           "ORDER BY c.fechaPublicacion DESC")
    List<CampanaSeguridad> findActivasPorMarca(@Param("marca") String marca);
}
