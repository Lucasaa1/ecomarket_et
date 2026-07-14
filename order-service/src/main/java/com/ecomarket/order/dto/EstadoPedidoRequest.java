package com.ecomarket.order.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ecomarket.order.model.EstadoPedido;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Datos requeridos para cambiar el estado de un pedido")
public record EstadoPedidoRequest(
        @Schema(description = "Estado nuevo del pedido. Debe enviarse exactamente en mayusculas.", example = "CANCELADO", allowableValues = {"PENDIENTE", "PAGADO", "ENTREGADO", "CANCELADO"}, requiredMode = Schema.RequiredMode.REQUIRED)
        @JsonProperty("estado")
        @NotNull(message = "El estado es obligatorio")
        EstadoPedido estado
) {
}
