package com.ecomarket.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Usuario registrado en EcoMarket")
public record UsuarioResponse(
        @Schema(description = "Identificador unico del usuario", example = "1")
        Integer id,
        @Schema(description = "Nombre del usuario", example = "Ana")
        String nombre,
        @Schema(description = "Correo electronico del usuario", example = "ana@mail.com")
        String correo,
        @Schema(description = "Rol asignado al usuario", example = "CLIENTE")
        String rol
) {
}
