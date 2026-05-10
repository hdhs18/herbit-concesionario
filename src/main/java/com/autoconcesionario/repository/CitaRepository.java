package com.autoconcesionario.repository;

import com.autoconcesionario.entity.Cita;
import com.autoconcesionario.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface CitaRepository extends JpaRepository<Cita, Long> {

    List<Cita> findByUsuarioOrderByFechaDesc(Usuario usuario);

    List<Cita> findByEstadoOrderByFechaAsc(String estado);

    List<Cita> findByFechaAndEstadoNot(LocalDate fecha, String estado);

    @Query("SELECT c FROM Cita c ORDER BY c.fecha DESC, c.hora DESC")
    List<Cita> findAllOrderByFechaDesc();

    long countByEstado(String estado);
}
