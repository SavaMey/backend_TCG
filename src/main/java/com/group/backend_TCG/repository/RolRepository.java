package com.group.backend_TCG.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

import com.group.backend_TCG.entity.Rol;

public interface RolRepository extends JpaRepository<Rol, Long> {
    Optional<Rol> findByNombreIgnoreCase(String nombre);
}
