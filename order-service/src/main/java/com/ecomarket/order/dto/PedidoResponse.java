package com.ecomarket.order.dto;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Pedido registrado en el sistema")
public record PedidoResponse(
        @Schema(description = "Identificador unico del pedido", example = "1")
        Integer id,
        @Schema(description = "Identificador del usuario comprador", example = "1")
        Integer usuarioId,
        @Schema(description = "Identificador del producto comprado", example = "2")
        Integer productoId,
        @Schema(description = "Nombre del producto comprado", example = "Manzana")
        String productoNombre,
        @Schema(description = "Cantidad solicitada", example = "3")
        Integer cantidad,
        @Schema(description = "Fecha de creacion del pedido", example = "2026-06-30T10:00:00")
        LocalDateTime fecha,
        @Schema(description = "Estado actual del pedido", example = "PENDIENTE")
        String estado,
        @Schema(description = "Monto total del pedido", example = "3600.0")
        Double monto
) {
}
