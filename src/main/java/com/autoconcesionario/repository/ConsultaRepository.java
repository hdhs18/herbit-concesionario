package com.autoconcesionario.repository;

import com.autoconcesionario.entity.Consulta;
import com.autoconcesionario.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConsultaRepository extends JpaRepository<Consulta, Long> {

    List<Consulta> findByUsuarioOrderByFechaCreacionDesc(Usuario usuario);

    List<Consulta> findByEstadoOrderByFechaCreacionAsc(String estado);

    List<Consulta> findAllByOrderByFechaCreacionDesc();

    long countByEstado(String estado);
}
