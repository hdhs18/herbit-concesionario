package com.autoconcesionario.repository;

import com.autoconcesionario.entity.Promocion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface PromocionRepository extends JpaRepository<Promocion, Long> {

    List<Promocion> findByActivaTrueOrderByFechaCreacionDesc();

    @Query("SELECT p FROM Promocion p WHERE p.activa = true " +
           "AND p.fechaInicio <= :hoy AND p.fechaFin >= :hoy")
    List<Promocion> findVigentes(@Param("hoy") LocalDate hoy);
}
