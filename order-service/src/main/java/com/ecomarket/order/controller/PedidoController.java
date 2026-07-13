package com.ecomarket.order.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import com.ecomarket.order.dto.EstadoPedidoRequest;
import com.ecomarket.order.dto.PedidoRequest;
import com.ecomarket.order.dto.PedidoResponse;
import com.ecomarket.order.service.PedidoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/v1/pedidos")
@CrossOrigin(origins = "*", methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PATCH, RequestMethod.PUT, RequestMethod.DELETE, RequestMethod.OPTIONS})
@RequiredArgsConstructor
@Tag(name = "Pedidos", description = "Operaciones de creacion, consulta, eliminacion y cambio de estado de pedidos")
@SecurityRequirement(name = "bearerAuth")
public class PedidoController {

    private final PedidoService pedidoService;

    @Operation(summary = "Crear pedido", description = "Registra un nuevo pedido para el usuario autenticado y descuenta el stock del producto asociado.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pedido creado correctamente"),
            @ApiResponse(responseCode = "400", description = "Solicitud invalida"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado"),
            @ApiResponse(responseCode = "409", description = "Stock insuficiente"),
            @ApiResponse(responseCode = "502", description = "Error al comunicarse con el catalogo")
    })
    @PostMapping
    public ResponseEntity<PedidoResponse> crearPedido(@Valid @RequestBody PedidoRequest request) {
        log.info("HTTP POST /api/v1/pedidos iniciado para producto {}", request.productoId());
        PedidoResponse response = pedidoService.crearPedido(request);
        log.info("HTTP POST /api/v1/pedidos finalizado con id {}", response.id());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Listar pedidos", description = "Obtiene pedidos. ADMIN ve todos; CLIENTE solo ve sus propios pedidos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedidos encontrados"),
            @ApiResponse(responseCode = "204", description = "No existen pedidos registrados"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "502", description = "Error al comunicarse con el catalogo")
    })
    @GetMapping
    public ResponseEntity<List<PedidoResponse>> listarPedidos() {
        log.info("HTTP GET /api/v1/pedidos iniciado");
        List<PedidoResponse> pedidos = pedidoService.listarPedidos();
        log.info("HTTP GET /api/v1/pedidos finalizado. Total={}", pedidos.size());
        if (pedidos.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(pedidos);
    }

    @Operation(summary = "Obtener pedido", description = "Obtiene un pedido por su identificador. CLIENTE solo puede consultar pedidos propios.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedido encontrado"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Pedido no encontrado"),
            @ApiResponse(responseCode = "502", description = "Error al comunicarse con el catalogo")
    })
    @GetMapping("/{id}")
    public ResponseEntity<PedidoResponse> obtenerPedido(@PathVariable @Positive(message = "El id debe ser mayor que 0") Integer id) {
        log.info("HTTP GET /api/v1/pedidos/{} iniciado", id);
        PedidoResponse pedido = pedidoService.obtenerPedido(id);
        log.info("HTTP GET /api/v1/pedidos/{} finalizado", id);
        return ResponseEntity.ok(pedido);
    }

    @Operation(summary = "Eliminar pedido", description = "Elimina un pedido por su identificador. CLIENTE solo puede eliminar pedidos propios.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Pedido eliminado correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Pedido no encontrado"),
            @ApiResponse(responseCode = "502", description = "Error al comunicarse con el catalogo")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarPedido(@PathVariable @Positive(message = "El id debe ser mayor que 0") Integer id) {
        log.info("HTTP DELETE /api/v1/pedidos/{} iniciado", id);
        pedidoService.eliminarPedido(id);
        log.info("HTTP DELETE /api/v1/pedidos/{} finalizado", id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Cambiar estado de pedido", description = "Actualiza el estado de un pedido existente. CLIENTE solo puede cancelar pedidos propios; ADMIN puede usar los estados permitidos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado correctamente"),
            @ApiResponse(responseCode = "400", description = "Solicitud invalida"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Pedido no encontrado"),
            @ApiResponse(responseCode = "502", description = "Error al comunicarse con el catalogo")
    })
    @PatchMapping("/{id}/estado")
    public ResponseEntity<PedidoResponse> cambiarEstado(
            @PathVariable @Positive(message = "El id debe ser mayor que 0") Integer id,
            @Valid @RequestBody EstadoPedidoRequest request
    ) {
        log.info("HTTP PATCH /api/v1/pedidos/{}/estado iniciado con estado {}", id, request.estado());
        PedidoResponse pedido = pedidoService.cambiarEstado(id, request.estado());
        log.info("HTTP PATCH /api/v1/pedidos/{}/estado finalizado", id);
        return ResponseEntity.ok(pedido);
    }
}
