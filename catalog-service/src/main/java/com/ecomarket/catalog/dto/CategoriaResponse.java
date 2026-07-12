package com.ecomarket.catalog.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Categoria del catalogo")
public record CategoriaResponse(
        @Schema(description = "Identificador unico de la categoria", example = "1")
        Integer id,
        @Schema(description = "Nombre de la categoria", example = "Frutas")
        String nombre
) {
}
