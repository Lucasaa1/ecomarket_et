package com.ecomarket.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Respuesta de autenticacion con token JWT")
public record LoginResponse(
        @Schema(description = "Token JWT firmado", example = "eyJhbGciOiJIUzI1NiJ9...")
        String token,
        @Schema(description = "Tipo de token", example = "Bearer")
        String tipo,
        @Schema(description = "Milisegundos hasta la expiracion", example = "86400000")
        Integer expiraEn,
        @Schema(description = "Usuario autenticado")
        UsuarioResponse usuario
) {
}
