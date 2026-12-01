package com.group.backend_TCG.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.group.backend_TCG.entity.Usuario;
import com.group.backend_TCG.exception.RecursoNoEncontradoException;
import com.group.backend_TCG.repository.RolRepository;
import com.group.backend_TCG.repository.UsuarioRepository;

@Component
public class AdminBootstrap implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${ADMIN_NAME:}")
    private String nombre;

    @Value("${ADMIN_EMAIL:}")
    private String email;

    @Value("${ADMIN_PASSWORD:}")
    private String password;

    public AdminBootstrap(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (nombre.isBlank() || email.isBlank() || password.isBlank()) {
            return;
        }

        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            return;
        }

        var rolAdmin = rolRepository.findByNombreIgnoreCase("ADMIN")
                .orElseThrow(() ->
                        new RecursoNoEncontradoException("No existe el rol ADMIN"));

        Usuario admin = new Usuario();
        admin.setNombre(nombre.trim());
        admin.setEmail(email.trim());
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRol(rolAdmin);
        admin.setActivo(true);

        usuarioRepository.save(admin);
    }
}