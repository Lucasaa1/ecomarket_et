package com.ecomarket.order.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecomarket.order.client.CatalogClient;
import com.ecomarket.order.dto.InventarioRequest;
import com.ecomarket.order.dto.PedidoRequest;
import com.ecomarket.order.dto.PedidoResponse;
import com.ecomarket.order.dto.ProductoDTO;
import com.ecomarket.order.exception.RecursoNoEncontradoException;
import com.ecomarket.order.exception.ServicioRemotoException;
import com.ecomarket.order.exception.StockInsuficienteException;
import com.ecomarket.order.model.EstadoPedido;
import com.ecomarket.order.model.Pedido;
import com.ecomarket.order.repository.PedidoRepository;
import com.ecomarket.order.security.UsuarioAutenticado;
import feign.FeignException;
import feign.Request;
import feign.Response;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private CatalogClient catalogClient;

    @InjectMocks
    private PedidoService pedidoService;

    @BeforeEach
    void setUp() {
        autenticarUsuario(1, "ADMIN");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("shouldCreateOrderSuccessfully")
    void shouldCreateOrderSuccessfully() {
        // Arrange
        PedidoRequest request = new PedidoRequest(99, 2, 3);
        ProductoDTO producto = producto(2, "Manzana", 1200.0, 10);
        ProductoDTO productoActualizado = producto(2, "Manzana", 1200.0, 7);
        Pedido guardado = pedido(5, 1, 2, 3, "PENDIENTE", 3600.0);

        when(catalogClient.obtenerProducto(2)).thenReturn(producto);
        when(catalogClient.descontarStock(2, new InventarioRequest(3))).thenReturn(productoActualizado);
        when(pedidoRepository.save(any(Pedido.class))).thenReturn(guardado);

        // Act
        PedidoResponse response = pedidoService.crearPedido(request);

        // Assert
        assertEquals(5, response.id());
        assertEquals("Manzana", response.productoNombre());
        assertEquals(3600.0, response.monto());
        ArgumentCaptor<Pedido> captor = ArgumentCaptor.forClass(Pedido.class);
        verify(pedidoRepository).save(captor.capture());
        assertEquals(1, captor.getValue().getUsuarioId());
        assertEquals("PENDIENTE", captor.getValue().getEstado());
    }

    @Test
    @DisplayName("shouldReturnOrderById")
    void shouldReturnOrderById() {
        // Arrange
        Pedido pedido = pedido(5, 1, 2, 3, "PENDIENTE", 3600.0);
        when(pedidoRepository.findById(5)).thenReturn(Optional.of(pedido));
        when(catalogClient.obtenerProducto(2)).thenReturn(producto(2, "Manzana", 1200.0, 10));

        // Act
        PedidoResponse response = pedidoService.obtenerPedido(5);

        // Assert
        assertEquals(5, response.id());
        assertEquals("Manzana", response.productoNombre());
    }

    @Test
    @DisplayName("shouldRestoreStockOnceWhenDeletingActiveOrderWithQuantityOne")
    void shouldRestoreStockOnceWhenDeletingActiveOrderWithQuantityOne() {
        // Arrange
        Pedido pedido = pedido(5, 1, 2, 1, "PENDIENTE", 1200.0);
        when(pedidoRepository.findById(5)).thenReturn(Optional.of(pedido));
        when(catalogClient.restaurarStock(2, new InventarioRequest(1))).thenReturn(producto(2, "Manzana", 1200.0, 10));

        // Act
        pedidoService.eliminarPedido(5);

        // Assert
        verify(catalogClient, times(1)).restaurarStock(2, new InventarioRequest(1));
        verify(pedidoRepository).saveAndFlush(pedido);
        verify(pedidoRepository).delete(pedido);
    }

    @Test
    @DisplayName("shouldRestoreStockOnceWhenDeletingActiveOrderWithQuantityTwo")
    void shouldRestoreStockOnceWhenDeletingActiveOrderWithQuantityTwo() {
        // Arrange
        Pedido pedido = pedido(5, 1, 2, 2, "PENDIENTE", 2400.0);
        when(pedidoRepository.findById(5)).thenReturn(Optional.of(pedido));
        when(catalogClient.restaurarStock(2, new InventarioRequest(2))).thenReturn(producto(2, "Manzana", 1200.0, 11));

        // Act
        pedidoService.eliminarPedido(5);

        // Assert
        verify(catalogClient, times(1)).restaurarStock(2, new InventarioRequest(2));
        verify(pedidoRepository).saveAndFlush(pedido);
        verify(pedidoRepository).delete(pedido);
    }

    @Test
    @DisplayName("shouldUpdateOrderStatusSuccessfully")
    void shouldUpdateOrderStatusSuccessfully() {
        // Arrange
        Pedido pedido = pedido(5, 1, 2, 3, "PENDIENTE", 3600.0);
        when(pedidoRepository.findById(5)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);
        when(catalogClient.obtenerProducto(2)).thenReturn(producto(2, "Manzana", 1200.0, 10));

        // Act
        PedidoResponse response = pedidoService.cambiarEstado(5, EstadoPedido.PAGADO);

        // Assert
        assertEquals("PAGADO", response.estado());
        verify(catalogClient, never()).restaurarStock(any(), any());
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenOrderDoesNotExist")
    void shouldThrowExceptionWhenOrderDoesNotExist() {
        // Arrange
        when(pedidoRepository.findById(99)).thenReturn(Optional.empty());

        // Act
        RecursoNoEncontradoException exception = assertThrows(
                RecursoNoEncontradoException.class,
                () -> pedidoService.obtenerPedido(99)
        );

        // Assert
        assertEquals("Pedido no encontrado", exception.getMessage());
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenProductDoesNotExist")
    void shouldThrowExceptionWhenProductDoesNotExist() {
        // Arrange
        PedidoRequest request = new PedidoRequest(1, 99, 3);
        when(catalogClient.obtenerProducto(99)).thenReturn(null);

        // Act
        RecursoNoEncontradoException exception = assertThrows(
                RecursoNoEncontradoException.class,
                () -> pedidoService.crearPedido(request)
        );

        // Assert
        assertEquals("Producto no encontrado", exception.getMessage());
        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenStockIsInsufficient")
    void shouldThrowExceptionWhenStockIsInsufficient() {
        // Arrange
        PedidoRequest request = new PedidoRequest(1, 2, 30);
        when(catalogClient.obtenerProducto(2)).thenReturn(producto(2, "Manzana", 1200.0, 10));

        // Act
        StockInsuficienteException exception = assertThrows(
                StockInsuficienteException.class,
                () -> pedidoService.crearPedido(request)
        );

        // Assert
        assertEquals("Stock insuficiente para el producto solicitado", exception.getMessage());
        verify(catalogClient, never()).descontarStock(any(), any());
    }

    @Test
    @DisplayName("shouldRestoreStockWhenOrderIsCancelled")
    void shouldRestoreStockWhenOrderIsCancelled() {
        // Arrange
        Pedido pedido = pedido(5, 1, 2, 3, "PENDIENTE", 3600.0);
        when(pedidoRepository.findById(5)).thenReturn(Optional.of(pedido));
        when(catalogClient.restaurarStock(2, new InventarioRequest(3))).thenReturn(producto(2, "Manzana", 1200.0, 13));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);
        when(catalogClient.obtenerProducto(2)).thenReturn(producto(2, "Manzana", 1200.0, 13));

        // Act
        PedidoResponse response = pedidoService.cambiarEstado(5, EstadoPedido.CANCELADO);

        // Assert
        assertEquals("CANCELADO", response.estado());
        verify(catalogClient, times(1)).restaurarStock(2, new InventarioRequest(3));
        verify(pedidoRepository).saveAndFlush(pedido);
    }

    @Test
    @DisplayName("shouldListOrdersWithProductNames")
    void shouldListOrdersWithProductNames() {
        // Arrange
        when(pedidoRepository.findAll()).thenReturn(List.of(pedido(5, 1, 2, 3, "PENDIENTE", 3600.0)));
        when(catalogClient.obtenerProducto(2)).thenReturn(producto(2, "Manzana", 1200.0, 10));

        // Act
        List<PedidoResponse> pedidos = pedidoService.listarPedidos();

        // Assert
        assertEquals(1, pedidos.size());
        assertEquals("Manzana", pedidos.get(0).productoNombre());
    }

    @Test
    @DisplayName("shouldListOnlyAuthenticatedCustomerOrders")
    void shouldListOnlyAuthenticatedCustomerOrders() {
        // Arrange
        autenticarUsuario(1, "CLIENTE");
        when(pedidoRepository.findAllByUsuarioId(1)).thenReturn(List.of(pedido(5, 1, 2, 3, "PENDIENTE", 3600.0)));
        when(catalogClient.obtenerProducto(2)).thenReturn(producto(2, "Manzana", 1200.0, 10));

        // Act
        List<PedidoResponse> pedidos = pedidoService.listarPedidos();

        // Assert
        assertEquals(1, pedidos.size());
        assertEquals(1, pedidos.get(0).usuarioId());
        verify(pedidoRepository, never()).findAll();
    }

    @Test
    @DisplayName("shouldRejectAccessToAnotherCustomerOrder")
    void shouldRejectAccessToAnotherCustomerOrder() {
        // Arrange
        autenticarUsuario(1, "CLIENTE");
        when(pedidoRepository.findById(5)).thenReturn(Optional.of(pedido(5, 2, 2, 3, "PENDIENTE", 3600.0)));

        // Act
        AccessDeniedException exception = assertThrows(
                AccessDeniedException.class,
                () -> pedidoService.obtenerPedido(5)
        );

        // Assert
        assertEquals("No puedes operar pedidos de otro usuario", exception.getMessage());
    }

    @Test
    @DisplayName("shouldAllowCustomerToCancelOwnOrder")
    void shouldAllowCustomerToCancelOwnOrder() {
        // Arrange
        autenticarUsuario(1, "CLIENTE");
        Pedido pedido = pedido(5, 1, 2, 3, "PENDIENTE", 3600.0);
        when(pedidoRepository.findById(5)).thenReturn(Optional.of(pedido));
        when(catalogClient.restaurarStock(2, new InventarioRequest(3))).thenReturn(producto(2, "Manzana", 1200.0, 13));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);
        when(catalogClient.obtenerProducto(2)).thenReturn(producto(2, "Manzana", 1200.0, 13));

        // Act
        PedidoResponse response = pedidoService.cambiarEstado(5, EstadoPedido.CANCELADO);

        // Assert
        assertEquals("CANCELADO", response.estado());
    }

    @Test
    @DisplayName("shouldRejectCustomerNonCancelStatusChange")
    void shouldRejectCustomerNonCancelStatusChange() {
        // Arrange
        autenticarUsuario(1, "CLIENTE");
        when(pedidoRepository.findById(5)).thenReturn(Optional.of(pedido(5, 1, 2, 3, "PENDIENTE", 3600.0)));

        // Act
        AccessDeniedException exception = assertThrows(
                AccessDeniedException.class,
                () -> pedidoService.cambiarEstado(5, EstadoPedido.PAGADO)
        );

        // Assert
        assertEquals("Los clientes solo pueden cancelar sus propios pedidos", exception.getMessage());
        verify(catalogClient, never()).restaurarStock(any(), any());
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    @DisplayName("shouldNotRestoreStockWhenDeletedOrderIsAlreadyCancelled")
    void shouldNotRestoreStockWhenDeletedOrderIsAlreadyCancelled() {
        // Arrange
        Pedido pedido = pedido(5, 1, 2, 3, "CANCELADO", 3600.0);
        when(pedidoRepository.findById(5)).thenReturn(Optional.of(pedido));

        // Act
        pedidoService.eliminarPedido(5);

        // Assert
        verify(catalogClient, never()).restaurarStock(any(), any());
        verify(pedidoRepository).delete(pedido);
    }

    @Test
    @DisplayName("shouldNotRestoreStockAgainWhenDeletingAfterCancellation")
    void shouldNotRestoreStockAgainWhenDeletingAfterCancellation() {
        // Arrange
        Pedido pedido = pedido(5, 1, 2, 1, "PENDIENTE", 1200.0);
        when(pedidoRepository.findById(5)).thenReturn(Optional.of(pedido), Optional.of(pedido));
        when(catalogClient.restaurarStock(2, new InventarioRequest(1))).thenReturn(producto(2, "Manzana", 1200.0, 10));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);
        when(catalogClient.obtenerProducto(2)).thenReturn(producto(2, "Manzana", 1200.0, 10));

        // Act
        pedidoService.cambiarEstado(5, EstadoPedido.CANCELADO);
        pedidoService.eliminarPedido(5);

        // Assert
        verify(catalogClient, times(1)).restaurarStock(2, new InventarioRequest(1));
        verify(pedidoRepository).delete(pedido);
    }

    @Test
    @DisplayName("shouldNotRestoreStockAgainWhenCancellationIsRequestedTwice")
    void shouldNotRestoreStockAgainWhenCancellationIsRequestedTwice() {
        // Arrange
        Pedido pedido = pedido(5, 1, 2, 1, "PENDIENTE", 1200.0);
        when(pedidoRepository.findById(5)).thenReturn(Optional.of(pedido), Optional.of(pedido));
        when(catalogClient.restaurarStock(2, new InventarioRequest(1))).thenReturn(producto(2, "Manzana", 1200.0, 10));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);
        when(catalogClient.obtenerProducto(2)).thenReturn(producto(2, "Manzana", 1200.0, 10));

        // Act
        pedidoService.cambiarEstado(5, EstadoPedido.CANCELADO);
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.cambiarEstado(5, EstadoPedido.CANCELADO)
        );

        // Assert
        assertEquals("El pedido ya esta cancelado y no puede cambiar de estado", exception.getMessage());
        verify(catalogClient, times(1)).restaurarStock(2, new InventarioRequest(1));
    }

    @Test
    @DisplayName("shouldRejectRepeatedCancellationWithoutRestoringStock")
    void shouldRejectRepeatedCancellationWithoutRestoringStock() {
        // Arrange
        when(pedidoRepository.findById(5)).thenReturn(Optional.of(pedido(5, 1, 2, 3, "CANCELADO", 3600.0)));

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.cambiarEstado(5, EstadoPedido.CANCELADO)
        );

        // Assert
        assertEquals("El pedido ya esta cancelado y no puede cambiar de estado", exception.getMessage());
        verify(catalogClient, never()).restaurarStock(any(), any());
        verify(pedidoRepository, never()).saveAndFlush(any());
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    @DisplayName("shouldRejectNullStatus")
    void shouldRejectNullStatus() {
        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.cambiarEstado(5, null)
        );

        // Assert
        assertEquals("El estado es obligatorio", exception.getMessage());
        verify(catalogClient, never()).restaurarStock(any(), any());
        verify(pedidoRepository, never()).saveAndFlush(any());
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    @DisplayName("shouldRestoreStockWhenRepositorySaveFailsAfterDiscount")
    void shouldRestoreStockWhenRepositorySaveFailsAfterDiscount() {
        // Arrange
        PedidoRequest request = new PedidoRequest(1, 2, 3);
        when(catalogClient.obtenerProducto(2)).thenReturn(producto(2, "Manzana", 1200.0, 10));
        when(catalogClient.descontarStock(2, new InventarioRequest(3))).thenReturn(producto(2, "Manzana", 1200.0, 7));
        when(catalogClient.restaurarStock(2, new InventarioRequest(3))).thenReturn(producto(2, "Manzana", 1200.0, 10));
        when(pedidoRepository.save(any(Pedido.class))).thenThrow(new IllegalStateException("DB error"));

        // Act
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> pedidoService.crearPedido(request)
        );

        // Assert
        assertEquals("DB error", exception.getMessage());
        verify(catalogClient).restaurarStock(2, new InventarioRequest(3));
    }

    @Test
    @DisplayName("shouldMapCatalogNotFoundWhenCreatingOrder")
    void shouldMapCatalogNotFoundWhenCreatingOrder() {
        // Arrange
        when(catalogClient.obtenerProducto(99)).thenThrow(feignException(404));

        // Act
        RecursoNoEncontradoException exception = assertThrows(
                RecursoNoEncontradoException.class,
                () -> pedidoService.crearPedido(new PedidoRequest(1, 99, 1))
        );

        // Assert
        assertEquals("Producto no encontrado", exception.getMessage());
    }

    @Test
    @DisplayName("shouldMapCatalogBadRequestWhenCreatingOrder")
    void shouldMapCatalogBadRequestWhenCreatingOrder() {
        // Arrange
        when(catalogClient.obtenerProducto(2)).thenThrow(feignException(400));

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.crearPedido(new PedidoRequest(1, 2, 1))
        );

        // Assert
        assertEquals("Solicitud invalida al consultar catalogo", exception.getMessage());
    }

    @Test
    @DisplayName("shouldMapGenericCatalogErrorWhenCreatingOrder")
    void shouldMapGenericCatalogErrorWhenCreatingOrder() {
        // Arrange
        when(catalogClient.obtenerProducto(2)).thenThrow(feignException(500));

        // Act
        ServicioRemotoException exception = assertThrows(
                ServicioRemotoException.class,
                () -> pedidoService.crearPedido(new PedidoRequest(1, 2, 1))
        );

        // Assert
        assertEquals("No fue posible consultar el catalogo de productos", exception.getMessage());
    }

    @Test
    @DisplayName("shouldMapBadRequestWhenDiscountingStock")
    void shouldMapBadRequestWhenDiscountingStock() {
        // Arrange
        when(catalogClient.obtenerProducto(2)).thenReturn(producto(2, "Manzana", 1200.0, 10));
        when(catalogClient.descontarStock(2, new InventarioRequest(3))).thenThrow(feignException(400));

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.crearPedido(new PedidoRequest(1, 2, 3))
        );

        // Assert
        assertEquals("Solicitud invalida al descontar inventario", exception.getMessage());
    }

    @Test
    @DisplayName("shouldMapConflictWhenDiscountingStock")
    void shouldMapConflictWhenDiscountingStock() {
        // Arrange
        when(catalogClient.obtenerProducto(2)).thenReturn(producto(2, "Manzana", 1200.0, 10));
        when(catalogClient.descontarStock(2, new InventarioRequest(3))).thenThrow(feignException(409));

        // Act
        StockInsuficienteException exception = assertThrows(
                StockInsuficienteException.class,
                () -> pedidoService.crearPedido(new PedidoRequest(1, 2, 3))
        );

        // Assert
        assertEquals("Stock insuficiente para el producto solicitado", exception.getMessage());
    }

    @Test
    @DisplayName("shouldMapForbiddenWhenDiscountingStock")
    void shouldMapForbiddenWhenDiscountingStock() {
        // Arrange
        when(catalogClient.obtenerProducto(2)).thenReturn(producto(2, "Manzana", 1200.0, 10));
        when(catalogClient.descontarStock(2, new InventarioRequest(3))).thenThrow(feignException(403));

        // Act
        AccessDeniedException exception = assertThrows(
                AccessDeniedException.class,
                () -> pedidoService.crearPedido(new PedidoRequest(1, 2, 3))
        );

        // Assert
        assertEquals("Acceso denegado al modificar inventario", exception.getMessage());
    }

    @Test
    @DisplayName("shouldMapUnauthorizedWhenRestoringStock")
    void shouldMapUnauthorizedWhenRestoringStock() {
        // Arrange
        Pedido pedido = pedido(5, 1, 2, 3, "PENDIENTE", 3600.0);
        when(pedidoRepository.findById(5)).thenReturn(Optional.of(pedido));
        when(catalogClient.restaurarStock(2, new InventarioRequest(3))).thenThrow(feignException(401));

        // Act
        BadCredentialsException exception = assertThrows(
                BadCredentialsException.class,
                () -> pedidoService.eliminarPedido(5)
        );

        // Assert
        assertEquals("No autenticado para modificar inventario", exception.getMessage());
        verify(pedidoRepository, never()).delete(any());
    }

    private ProductoDTO producto(Integer id, String nombre, Double precio, Integer stock) {
        return new ProductoDTO(id, nombre, "Producto organico", precio, stock, 1);
    }

    private void autenticarUsuario(Integer id, String rol) {
        UsuarioAutenticado usuario = new UsuarioAutenticado(id, "usuario" + id + "@mail.com", rol);
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                usuario,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + rol))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private Pedido pedido(Integer id, Integer usuarioId, Integer productoId, Integer cantidad, String estado, Double monto) {
        return Pedido.builder()
                .id(id)
                .usuarioId(usuarioId)
                .productoId(productoId)
                .cantidad(cantidad)
                .fecha(LocalDateTime.of(2026, 6, 30, 10, 0))
                .estado(estado)
                .monto(monto)
                .build();
    }

    private FeignException feignException(int status) {
        Request request = Request.create(
                Request.HttpMethod.GET,
                "/api/v1/productos/2",
                Map.of(),
                null,
                StandardCharsets.UTF_8,
                null
        );
        Response response = Response.builder()
                .status(status)
                .reason("error")
                .request(request)
                .build();
        return FeignException.errorStatus("catalog", response);
    }
}
