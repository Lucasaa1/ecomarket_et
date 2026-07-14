package com.ecomarket.order.exception;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "Respuesta estandar de error del servicio de pedidos")
public record ErrorResponse(
        @Schema(description = "Fecha y hora del error", example = "2026-07-12T21:30:00")
        LocalDateTime timestamp,
        @Schema(description = "Codigo HTTP devuelto", example = "502")
        int status,
        @Schema(description = "Detalle legible del error", example = "No fue posible consultar el catalogo de productos")
        String mensaje
) {
}
