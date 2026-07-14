package com.ecomarket.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Datos requeridos para crear un pedido")
public record PedidoRequest(
        @Deprecated
        @Schema(
                description = "Campo obsoleto e ignorado. El backend usa exclusivamente el usuario autenticado del JWT.",
                example = "1",
                deprecated = true,
                requiredMode = Schema.RequiredMode.NOT_REQUIRED
        )
        Integer usuarioId,
        @Schema(description = "Identificador del producto comprado", example = "2", minimum = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "El producto es obligatorio")
        @Positive(message = "El producto debe ser mayor que 0")
        Integer productoId,
        @Schema(description = "Cantidad solicitada", example = "3", minimum = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser al menos 1")
        Integer cantidad
) {
}
