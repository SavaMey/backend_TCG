package com.group.backend_TCG.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PedidoUpdateRequest(
        @NotBlank(message = "El estado es obligatorio")
        @Pattern(
                regexp = "PENDIENTE|PAGADO|ENVIADO|COMPLETADO|CANCELADO",
                message = "Estado inválido. Usa PENDIENTE, PAGADO, ENVIADO, COMPLETADO o CANCELADO")
        String estado) {
}
