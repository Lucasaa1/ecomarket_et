package com.ecomarket.auth.exception;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "Respuesta estandar de error del servicio de autenticacion")
public record ErrorResponse(
        @Schema(description = "Fecha y hora del error", example = "2026-07-12T21:30:00")
        LocalDateTime timestamp,
        @Schema(description = "Codigo HTTP devuelto", example = "400")
        int status,
        @Schema(description = "Detalle legible del error", example = "correo: El correo debe tener un formato valido")
        String mensaje
) {
}
