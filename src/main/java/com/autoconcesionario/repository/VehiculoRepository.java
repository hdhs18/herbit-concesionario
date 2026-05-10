package com.autoconcesionario.repository;

import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.entity.Vehiculo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface VehiculoRepository extends JpaRepository<Vehiculo, Long> {
    List<Vehiculo> findByUsuarioIdAndActivoTrue(Long usuarioId);
    List<Vehiculo> findByUsuarioAndActivoTrue(Usuario usuario);
    Optional<Vehiculo> findByPlaca(String placa);
    boolean existsByPlaca(String placa);
}