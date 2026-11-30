package com.group.backend_TCG.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.group.backend_TCG.entity.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    List<Usuario> findAllByOrderByIdAsc();

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}
