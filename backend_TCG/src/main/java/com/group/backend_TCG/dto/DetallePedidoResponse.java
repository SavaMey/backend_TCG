package com.group.backend_TCG.dto;

public record DetallePedidoResponse(
        Long id,
        Long productoId,
        String productoNombre,
        Integer cantidad,
        Integer precioUnitario) {
}
