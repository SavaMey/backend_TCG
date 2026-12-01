package com.group.backend_TCG.service;

import java.util.List;

import jakarta.persistence.EntityManager;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.group.backend_TCG.dto.RegisterRequest;
import com.group.backend_TCG.dto.UsuarioCreateRequest;
import com.group.backend_TCG.dto.UsuarioResponse;
import com.group.backend_TCG.dto.UsuarioUpdateRequest;
import com.group.backend_TCG.entity.Rol;
import com.group.backend_TCG.entity.Usuario;
import com.group.backend_TCG.exception.RecursoEnConflictoException;
import com.group.backend_TCG.exception.RecursoNoEncontradoException;
import com.group.backend_TCG.repository.RolRepository;
import com.group.backend_TCG.repository.UsuarioRepository;

@Service
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final EntityManager entityManager;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            PasswordEncoder passwordEncoder,
            EntityManager entityManager) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.entityManager = entityManager;
    }

    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAllByOrderByIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    public UsuarioResponse buscarPorId(Long id) {
        return toResponse(obtenerEntidad(id));
    }

    @Transactional
    public UsuarioResponse registrarCliente(RegisterRequest request) {
        String email = request.email().trim();
        verificarEmailDisponible(email, null);

        Usuario usuario = new Usuario();
        usuario.setNombre(request.nombre().trim());
        usuario.setEmail(email);
        usuario.setPasswordHash(passwordEncoder.encode(request.password()));
        usuario.setRol(rolRepository.findByNombreIgnoreCase("CLIENTE")
                .orElseThrow(() ->
                        new RecursoNoEncontradoException("No existe el rol CLIENTE")));
        usuario.setActivo(true);

        usuarioRepository.saveAndFlush(usuario);
        entityManager.refresh(usuario);
        return toResponse(usuario);
    }

    @Transactional
    public UsuarioResponse crear(UsuarioCreateRequest request) {
        String email = request.email().trim();
        verificarEmailDisponible(email, null);

        Usuario usuario = new Usuario();
        usuario.setNombre(request.nombre().trim());
        usuario.setEmail(email);
        usuario.setPasswordHash(passwordEncoder.encode(request.password()));
        usuario.setRol(obtenerRol(request.rolId()));
        usuario.setActivo(request.activo() == null ? true : request.activo());

        usuarioRepository.saveAndFlush(usuario);
        entityManager.refresh(usuario);
        return toResponse(usuario);
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioUpdateRequest request) {
        Usuario usuario = obtenerEntidad(id);
        String email = request.email().trim();
        verificarEmailDisponible(email, id);

        usuario.setNombre(request.nombre().trim());
        usuario.setEmail(email);
        usuario.setRol(obtenerRol(request.rolId()));
        if (request.password() != null) {
            usuario.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        if (request.activo() != null) {
            usuario.setActivo(request.activo());
        }

        usuarioRepository.saveAndFlush(usuario);
        entityManager.refresh(usuario);
        return toResponse(usuario);
    }

    @Transactional
    public void desactivar(Long id) {
        Usuario usuario = obtenerEntidad(id);
        usuario.setActivo(false);
        usuarioRepository.save(usuario);
    }

    private Usuario obtenerEntidad(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con id " + id));
    }

    private Rol obtenerRol(Long rolId) {
        return rolRepository.findById(rolId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un rol con id " + rolId));
    }

    private void verificarEmailDisponible(String email, Long idActual) {
        boolean yaExiste = idActual == null
                ? usuarioRepository.existsByEmailIgnoreCase(email)
                : usuarioRepository.existsByEmailIgnoreCaseAndIdNot(email, idActual);
        if (yaExiste) {
            throw new RecursoEnConflictoException("Ya existe un usuario con ese email");
        }
    }

    private UsuarioResponse toResponse(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getEmail(),
                usuario.getRol().getId(),
                usuario.getRol().getNombre(),
                usuario.getActivo(),
                usuario.getCreadoEn());
    }
}