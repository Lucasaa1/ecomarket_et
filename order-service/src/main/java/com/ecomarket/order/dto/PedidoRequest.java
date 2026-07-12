package com.ecomarket.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Datos requeridos para crear un pedido")
public record PedidoRequest(
        @Schema(description = "Identificador del usuario comprador", example = "1")
        @NotNull(message = "El usuario es obligatorio")
        @Positive(message = "El usuario debe ser mayor que 0")
        Integer usuarioId,
        @Schema(description = "Identificador del producto comprado", example = "2")
        @NotNull(message = "El producto es obligatorio")
        @Positive(message = "El producto debe ser mayor que 0")
        Integer productoId,
        @Schema(description = "Cantidad solicitada", example = "3")
        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser al menos 1")
        Integer cantidad
) {
}
