package com.group.backend_TCG.dto;

import java.time.LocalDateTime;
import java.util.List;

public record PedidoResponse(
        Long id,
        Long usuarioId,
        String estado,
        Integer total,
        LocalDateTime creadoEn,
        List<DetallePedidoResponse> detalles) {
}
