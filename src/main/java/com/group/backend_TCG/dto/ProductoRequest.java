package com.group.backend_TCG.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ProductoRequest(
        @NotBlank(message = "El juego es obligatorio")
        @Size(max = 60, message = "El juego no puede superar 60 caracteres")
        String game,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 180, message = "El nombre no puede superar 180 caracteres")
        String name,
        String description,

        @NotNull(message = "El precio es obligatorio")
        @PositiveOrZero(message = "El precio debe ser mayor o igual a cero")
        Integer price,

        @Size(max = 1000, message = "La URL de imagen no puede superar 1000 caracteres")
        String image,

        @PositiveOrZero(message = "El stock debe ser mayor o igual a cero")
        Integer stock,

        Boolean activo) {
}
