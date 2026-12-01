package com.group.backend_TCG.controller;

import java.net.URI;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.group.backend_TCG.dto.AdminRegisterRequest;
import com.group.backend_TCG.dto.LoginRequest;
import com.group.backend_TCG.dto.LoginResponse;
import com.group.backend_TCG.dto.RegisterRequest;
import com.group.backend_TCG.dto.UsuarioCreateRequest;
import com.group.backend_TCG.dto.UsuarioResponse;
import com.group.backend_TCG.repository.UsuarioRepository;
import com.group.backend_TCG.security.JwtService;
import com.group.backend_TCG.service.UsuarioService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final UsuarioService usuarioService;

    @Value("${ADMIN_SIGNUP_CODE:}")
    private String adminSignupCode;

    public AuthController(
            UsuarioRepository usuarios,
            PasswordEncoder encoder,
            JwtService jwt,
            UsuarioService usuarioService) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
        this.usuarioService = usuarioService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        var usuario = usuarios.findByEmailIgnoreCase(request.email().trim()).orElse(null);

        if (usuario == null
                || !Boolean.TRUE.equals(usuario.getActivo())
                || !encoder.matches(request.password(), usuario.getPasswordHash())) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Correo o contraseña incorrectos"));
        }

        return ResponseEntity.ok(
                new LoginResponse(
                        jwt.create(usuario),
                        usuario.getId(),
                        usuario.getNombre(),
                        usuario.getEmail(),
                        usuario.getRol().getNombre()));
    }

    @PostMapping("/register")
    public ResponseEntity<UsuarioResponse> register(
            @Valid @RequestBody RegisterRequest request) {
        UsuarioResponse user = usuarioService.registrarCliente(request);

        return ResponseEntity
                .created(URI.create("/api/usuarios/" + user.id()))
                .body(user);
    }

    @PostMapping("/register-admin")
    public ResponseEntity<?> registerAdmin(
            @Valid @RequestBody AdminRegisterRequest request) {

        if (adminSignupCode.isBlank()
                || !adminSignupCode.equals(request.codigoInvitacion())) {
            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Código de invitación inválido"));
        }

        UsuarioResponse user = usuarioService.crear(
                new UsuarioCreateRequest(
                        request.nombre(),
                        request.email(),
                        request.password(),
                        1L,
                        true));

        return ResponseEntity
                .created(URI.create("/api/usuarios/" + user.id()))
                .body(user);
    }
}