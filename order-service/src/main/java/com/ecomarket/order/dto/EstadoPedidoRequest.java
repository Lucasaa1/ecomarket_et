package com.ecomarket.order.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Schema(description = "Datos requeridos para cambiar el estado de un pedido")
public record EstadoPedidoRequest(
        @Schema(description = "Estado nuevo del pedido", example = "PAGADO", allowableValues = {"PENDIENTE", "PAGADO", "ENTREGADO", "CANCELADO"}, requiredMode = Schema.RequiredMode.REQUIRED)
        @JsonProperty("estado")
        @NotBlank(message = "El estado es obligatorio")
        @Pattern(regexp = "PENDIENTE|PAGADO|ENTREGADO|CANCELADO", message = "El estado debe ser PENDIENTE, PAGADO, ENTREGADO o CANCELADO")
        String estado
) {
}
