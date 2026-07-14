package com.ecomarket.catalog.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Datos requeridos para crear o actualizar un producto")
public record ProductoRequest(
        @Schema(description = "Nombre comercial del producto", example = "Manzana", minLength = 2, maxLength = 120, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "El nombre del producto es obligatorio")
        @Size(min = 2, max = 120, message = "El nombre del producto debe tener entre 2 y 120 caracteres")
        String nombre,
        @Schema(description = "Descripcion del producto", example = "Manzana organica", minLength = 5, maxLength = 500, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "La descripcion del producto es obligatoria")
        @Size(min = 5, max = 500, message = "La descripcion debe tener entre 5 y 500 caracteres")
        String descripcion,
        @Schema(description = "Precio unitario del producto", example = "1200.0", minimum = "0.01", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "El precio es obligatorio")
        @Positive(message = "El precio debe ser mayor que 0")
        Double precio,
        @Schema(description = "Stock disponible", example = "10", minimum = "0", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "El stock es obligatorio")
        @Min(value = 0, message = "El stock no puede ser negativo")
        Integer stock,
        @Schema(description = "Identificador de la categoria asociada", example = "1", minimum = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "La categoria es obligatoria")
        @Positive(message = "La categoria debe ser mayor que 0")
        Integer categoriaId
) {
}
