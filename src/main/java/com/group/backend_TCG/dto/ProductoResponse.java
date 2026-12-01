package com.group.backend_TCG.dto;

public record ProductoResponse(
        Long id,
        String game,
        String name,
        String description,
        Integer price,
        String image,
        Integer stock,
        Boolean activo) {
}
