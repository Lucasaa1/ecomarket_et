package com.ecomarket.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Datos requeridos para crear o actualizar una categoria")
public record CategoriaRequest(
        @Schema(description = "Nombre de la categoria", example = "Frutas", minLength = 2, maxLength = 80, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "El nombre de la categoria es obligatorio")
        @Size(min = 2, max = 80, message = "El nombre de la categoria debe tener entre 2 y 80 caracteres")
        String nombre
) {
}
