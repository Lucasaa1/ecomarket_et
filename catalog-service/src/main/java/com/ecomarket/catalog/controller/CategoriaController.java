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

import com.ecomarket.catalog.dto.CategoriaRequest;
import com.ecomarket.catalog.dto.CategoriaResponse;
import com.ecomarket.catalog.service.CategoriaService;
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
@RequestMapping("/api/v1/categorias")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
@Tag(name = "Categorias", description = "Operaciones de administracion y consulta de categorias")
public class CategoriaController {

    private final CategoriaService categoriaService;

    @Operation(summary = "Crear categoria", description = "Registra una nueva categoria en el catalogo. Requiere rol ADMIN.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Categoria creada correctamente"),
            @ApiResponse(responseCode = "400", description = "Solicitud invalida"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "409", description = "Categoria duplicada")
    })
    @PostMapping
    public ResponseEntity<CategoriaResponse> crearCategoria(@Valid @RequestBody CategoriaRequest request) {
        log.info("HTTP POST /api/v1/categorias iniciado para nombre {}", request.nombre());
        CategoriaResponse response = categoriaService.crearCategoria(request);
        log.info("HTTP POST /api/v1/categorias finalizado con id {}", response.id());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Listar categorias", description = "Obtiene todas las categorias registradas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Categorias encontradas"),
            @ApiResponse(responseCode = "204", description = "No existen categorias registradas")
    })
    @GetMapping
    public ResponseEntity<List<CategoriaHateoasResponse>> listarCategorias() {
        log.info("HTTP GET /api/v1/categorias iniciado");
        List<CategoriaResponse> categorias = categoriaService.listarCategorias();
        log.info("HTTP GET /api/v1/categorias finalizado. Total={}", categorias.size());
        if (categorias.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(categorias.stream().map(this::agregarLinksListado).toList());
    }

    @Operation(summary = "Obtener categoria", description = "Obtiene una categoria por su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Categoria encontrada"),
            @ApiResponse(responseCode = "404", description = "Categoria no encontrada")
    })
    @GetMapping("/{id}")
    public ResponseEntity<CategoriaHateoasResponse> obtenerCategoria(@PathVariable @Positive(message = "El id debe ser mayor que 0") Integer id) {
        log.info("HTTP GET /api/v1/categorias/{} iniciado", id);
        CategoriaResponse categoria = categoriaService.obtenerCategoria(id);
        log.info("HTTP GET /api/v1/categorias/{} finalizado", id);
        return ResponseEntity.ok(agregarSelf(categoria));
    }

    @Operation(summary = "Actualizar categoria", description = "Actualiza los datos de una categoria existente. Requiere rol ADMIN.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Categoria actualizada correctamente"),
            @ApiResponse(responseCode = "400", description = "Solicitud invalida"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Categoria no encontrada"),
            @ApiResponse(responseCode = "409", description = "Categoria duplicada")
    })
    @PutMapping("/{id}")
    public ResponseEntity<CategoriaResponse> actualizarCategoria(
            @PathVariable @Positive(message = "El id debe ser mayor que 0") Integer id,
            @Valid @RequestBody CategoriaRequest request
    ) {
        log.info("HTTP PUT /api/v1/categorias/{} iniciado", id);
        CategoriaResponse categoria = categoriaService.actualizarCategoria(id, request);
        log.info("HTTP PUT /api/v1/categorias/{} finalizado", id);
        return ResponseEntity.ok(categoria);
    }

    @Operation(summary = "Eliminar categoria", description = "Elimina una categoria por su identificador. Requiere rol ADMIN.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "Categoria con productos asociados"),
            @ApiResponse(responseCode = "204", description = "Categoria eliminada correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Categoria no encontrada")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarCategoria(@PathVariable @Positive(message = "El id debe ser mayor que 0") Integer id) {
        log.info("HTTP DELETE /api/v1/categorias/{} iniciado", id);
        categoriaService.eliminarCategoria(id);
        log.info("HTTP DELETE /api/v1/categorias/{} finalizado", id);
        return ResponseEntity.noContent().build();
    }

    private CategoriaHateoasResponse agregarSelf(CategoriaResponse categoria) {
        return CategoriaHateoasResponse.of(categoria, Map.of(
                "self", LinkResponse.of(linkTo(methodOn(CategoriaController.class).obtenerCategoria(categoria.id())).withSelfRel().getHref())
        ));
    }

    private CategoriaHateoasResponse agregarLinksListado(CategoriaResponse categoria) {
        return CategoriaHateoasResponse.of(categoria, Map.of(
                "self", LinkResponse.of(linkTo(methodOn(CategoriaController.class).obtenerCategoria(categoria.id())).withSelfRel().getHref()),
                "update", LinkResponse.of(linkTo(methodOn(CategoriaController.class).actualizarCategoria(categoria.id(), null)).withRel("update").getHref())
        ));
    }

    public record CategoriaHateoasResponse(
            Integer id,
            String nombre,
            @JsonProperty("_links") Map<String, LinkResponse> links
    ) {
        private static CategoriaHateoasResponse of(CategoriaResponse categoria, Map<String, LinkResponse> links) {
            return new CategoriaHateoasResponse(categoria.id(), categoria.nombre(), links);
        }
    }

    public record LinkResponse(String href) {
        private static LinkResponse of(String href) {
            return new LinkResponse(href);
        }
    }
}
