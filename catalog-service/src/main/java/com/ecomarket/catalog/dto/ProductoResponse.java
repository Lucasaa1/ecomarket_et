package com.ecomarket.catalog.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Producto disponible en el catalogo")
public record ProductoResponse(
        @Schema(description = "Identificador unico del producto", example = "1")
        Integer id,
        @Schema(description = "Nombre comercial del producto", example = "Manzana")
        String nombre,
        @Schema(description = "Descripcion del producto", example = "Manzana organica")
        String descripcion,
        @Schema(description = "Precio unitario del producto", example = "1200.0")
        Double precio,
        @Schema(description = "Stock disponible", example = "10")
        Integer stock,
        @Schema(description = "Identificador de la categoria asociada", example = "1")
        Integer categoriaId
) {
}
