package com.ecomarket.catalog.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecomarket.catalog.dto.InventarioRequest;
import com.ecomarket.catalog.dto.ProductoRequest;
import com.ecomarket.catalog.dto.ProductoResponse;
import com.ecomarket.catalog.service.ProductoService;
import com.fasterxml.jackson.annotation.JsonProperty;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/v1/productos")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
@Tag(name = "Productos", description = "Operaciones de administracion, consulta e inventario de productos")
public class ProductoController {

    private final ProductoService productoService;

    @Operation(summary = "Crear producto", description = "Registra un nuevo producto en el catalogo. Requiere rol ADMIN.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Producto creado correctamente"),
            @ApiResponse(responseCode = "400", description = "Solicitud invalida"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Categoria no encontrada")
    })
    @PostMapping
    public ResponseEntity<ProductoResponse> crearProducto(@Valid @RequestBody ProductoRequest request) {
        log.info("HTTP POST /api/v1/productos iniciado para nombre {}", request.nombre());
        ProductoResponse response = productoService.crearProducto(request);
        log.info("HTTP POST /api/v1/productos finalizado con id {}", response.id());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Listar productos", description = "Obtiene todos los productos registrados en el catalogo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos encontrados"),
            @ApiResponse(responseCode = "204", description = "No existen productos registrados")
    })
    @GetMapping
    public ResponseEntity<List<ProductoHateoasResponse>> listarProductos() {
        log.info("HTTP GET /api/v1/productos iniciado");
        List<ProductoResponse> productos = productoService.listarProductos();
        log.info("HTTP GET /api/v1/productos finalizado. Total={}", productos.size());
        if (productos.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(productos.stream().map(this::agregarLinksListado).toList());
    }

    @Operation(summary = "Obtener producto", description = "Obtiene un producto por su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ProductoHateoasResponse> obtenerProducto(@PathVariable @Positive(message = "El id debe ser mayor que 0") Integer id) {
        log.info("HTTP GET /api/v1/productos/{} iniciado", id);
        ProductoResponse producto = productoService.obtenerProducto(id);
        log.info("HTTP GET /api/v1/productos/{} finalizado", id);
        return ResponseEntity.ok(agregarSelf(producto));
    }

    @Operation(summary = "Actualizar producto", description = "Actualiza los datos de un producto existente. Requiere rol ADMIN.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado correctamente"),
            @ApiResponse(responseCode = "400", description = "Solicitud invalida"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Producto o categoria no encontrado")
    })
    @PutMapping("/{id}")
    public ResponseEntity<ProductoResponse> actualizarProducto(
            @PathVariable @Positive(message = "El id debe ser mayor que 0") Integer id,
            @Valid @RequestBody ProductoRequest request
    ) {
        log.info("HTTP PUT /api/v1/productos/{} iniciado", id);
        ProductoResponse producto = productoService.actualizarProducto(id, request);
        log.info("HTTP PUT /api/v1/productos/{} finalizado", id);
        return ResponseEntity.ok(producto);
    }

    @Operation(summary = "Eliminar producto", description = "Elimina un producto por su identificador. Requiere rol ADMIN.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto eliminado correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarProducto(@PathVariable @Positive(message = "El id debe ser mayor que 0") Integer id) {
        log.info("HTTP DELETE /api/v1/productos/{} iniciado", id);
        productoService.eliminarProducto(id);
        log.info("HTTP DELETE /api/v1/productos/{} finalizado", id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Descontar stock", description = "Descuenta unidades del stock disponible de un producto. Requiere JWT con rol ADMIN o CLIENTE.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock descontado correctamente"),
            @ApiResponse(responseCode = "400", description = "Solicitud invalida"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado"),
            @ApiResponse(responseCode = "409", description = "Stock insuficiente")
    })
    @PostMapping("/{id}/stock/descontar")
    public ResponseEntity<ProductoResponse> descontarStock(
            @PathVariable @Positive(message = "El id debe ser mayor que 0") Integer id,
            @Valid @RequestBody InventarioRequest request
    ) {
        log.info("HTTP POST /api/v1/productos/{}/stock/descontar iniciado. cantidad={}", id, request.cantidad());
        ProductoResponse producto = productoService.descontarStock(id, request.cantidad());
        log.info("HTTP POST /api/v1/productos/{}/stock/descontar finalizado. stock={}", id, producto.stock());
        return ResponseEntity.ok(producto);
    }

    @Operation(summary = "Restaurar stock", description = "Restaura unidades al stock disponible de un producto. Requiere JWT con rol ADMIN o CLIENTE.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock restaurado correctamente"),
            @ApiResponse(responseCode = "400", description = "Solicitud invalida"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    })
    @PostMapping("/{id}/stock/restaurar")
    public ResponseEntity<ProductoResponse> restaurarStock(
            @PathVariable @Positive(message = "El id debe ser mayor que 0") Integer id,
            @Valid @RequestBody InventarioRequest request
    ) {
        log.info("HTTP POST /api/v1/productos/{}/stock/restaurar iniciado. cantidad={}", id, request.cantidad());
        ProductoResponse producto = productoService.restaurarStock(id, request.cantidad());
        log.info("HTTP POST /api/v1/productos/{}/stock/restaurar finalizado. stock={}", id, producto.stock());
        return ResponseEntity.ok(producto);
    }

    private ProductoHateoasResponse agregarSelf(ProductoResponse producto) {
        return ProductoHateoasResponse.of(producto, Map.of(
                "self", LinkResponse.of(linkTo(methodOn(ProductoController.class).obtenerProducto(producto.id())).withSelfRel().getHref())
        ));
    }

    private ProductoHateoasResponse agregarLinksListado(ProductoResponse producto) {
        return ProductoHateoasResponse.of(producto, Map.of(
                "self", LinkResponse.of(linkTo(methodOn(ProductoController.class).obtenerProducto(producto.id())).withSelfRel().getHref()),
                "delete", LinkResponse.of(linkTo(methodOn(ProductoController.class).eliminarProducto(producto.id())).withRel("delete").getHref())
        ));
    }

    public record ProductoHateoasResponse(
            Integer id,
            String nombre,
            String descripcion,
            Double precio,
            Integer stock,
            Integer categoriaId,
            @JsonProperty("_links") Map<String, LinkResponse> links
    ) {
        private static ProductoHateoasResponse of(ProductoResponse producto, Map<String, LinkResponse> links) {
            return new ProductoHateoasResponse(
                    producto.id(),
                    producto.nombre(),
                    producto.descripcion(),
                    producto.precio(),
                    producto.stock(),
                    producto.categoriaId(),
                    links
            );
        }
    }

    public record LinkResponse(String href) {
        private static LinkResponse of(String href) {
            return new LinkResponse(href);
        }
    }
}
