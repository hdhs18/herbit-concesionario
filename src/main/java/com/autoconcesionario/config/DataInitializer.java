package com.autoconcesionario.config;

import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Se ejecuta una sola vez al arrancar la aplicación.
 * Crea el usuario ADMIN por defecto si no existe ninguno.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {

        // ── ADMIN ──────────────────────────────────────────────────────
        if (!usuarioRepository.existsByEmail("admin@herbit.com")) {
            Usuario admin = new Usuario();
            admin.setNombre("Administrador Herbit");
            admin.setEmail("admin@herbit.com");
            admin.setPassword(passwordEncoder.encode("herbit2024"));
            admin.setTelefono("3001234567");
            admin.setRol("ADMIN");
            admin.setActivo(true);
            usuarioRepository.save(admin);
            log.info("✅ Usuario ADMIN creado: admin@herbit.com / herbit2024");
        }

        // ── CLIENTE DE PRUEBA ──────────────────────────────────────────
        if (!usuarioRepository.existsByEmail("cliente@herbit.com")) {
            Usuario cliente = new Usuario();
            cliente.setNombre("Cliente Demo");
            cliente.setEmail("cliente@herbit.com");
            cliente.setPassword(passwordEncoder.encode("cliente2024"));
            cliente.setTelefono("3109876543");
            cliente.setRol("CLIENTE");
            cliente.setActivo(true);
            usuarioRepository.save(cliente);
            log.info("✅ Usuario CLIENTE de prueba creado: cliente@herbit.com / cliente2024");
        }
    }
}
