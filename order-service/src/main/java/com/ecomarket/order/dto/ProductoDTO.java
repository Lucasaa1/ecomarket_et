package com.ecomarket.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Producto obtenido desde el servicio de catalogo")
public record ProductoDTO(
        @Schema(description = "Identificador unico del producto", example = "2")
        Integer id,
        @Schema(description = "Nombre comercial del producto", example = "Manzana Organica")
        String nombre,
        @Schema(description = "Descripcion del producto", example = "Manzana producida localmente")
        String descripcion,
        @Schema(description = "Precio unitario del producto", example = "1500.0")
        Double precio,
        @Schema(description = "Stock disponible del producto", example = "100")
        Integer stock,
        @Schema(description = "Identificador de la categoria asociada", example = "1")
        Integer categoriaId
) {
}
