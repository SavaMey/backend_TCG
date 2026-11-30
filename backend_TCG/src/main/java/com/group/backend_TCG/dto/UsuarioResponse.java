package com.group.backend_TCG.dto;

import java.time.LocalDateTime;

public record UsuarioResponse(
        Long id,
        String nombre,
        String email,
        Long rolId,
        String rolNombre,
        Boolean activo,
        LocalDateTime creadoEn) {
}
