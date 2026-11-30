package com.group.backend_TCG.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PedidoCreateRequest(
        @NotNull(message = "El id del usuario es obligatorio")
        @Positive(message = "El id del usuario debe ser positivo")
        Long usuarioId,

        @NotEmpty(message = "El pedido debe incluir al menos un producto")
        @Size(max = 100, message = "El pedido no puede tener más de 100 líneas")
        List<@Valid DetallePedidoRequest> detalles) {
}
