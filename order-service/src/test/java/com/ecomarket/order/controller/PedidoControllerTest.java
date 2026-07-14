package com.ecomarket.order.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecomarket.order.dto.PedidoResponse;
import com.ecomarket.order.exception.GlobalExceptionHandler;
import com.ecomarket.order.exception.RecursoNoEncontradoException;
import com.ecomarket.order.model.EstadoPedido;
import com.ecomarket.order.service.PedidoService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@ExtendWith(MockitoExtension.class)
class PedidoControllerTest {

    @Mock
    private PedidoService pedidoService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new PedidoController(pedidoService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    @DisplayName("shouldCreateOrderSuccessfully")
    void shouldCreateOrderSuccessfully() throws Exception {
        // Arrange
        when(pedidoService.crearPedido(any())).thenReturn(pedidoResponse(1));

        // Act and Assert
        mockMvc.perform(post("/api/v1/pedidos")
                        .contentType("application/json")
                        .content("""
                                {"usuarioId":1,"productoId":2,"cantidad":3}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.productoNombre").value("Manzana"))
                .andExpect(jsonPath("$._links").doesNotExist());
    }

    @Test
    @DisplayName("shouldListOrdersSuccessfully")
    void shouldListOrdersSuccessfully() throws Exception {
        // Arrange
        when(pedidoService.listarPedidos()).thenReturn(List.of(pedidoResponse(1)));

        // Act and Assert
        mockMvc.perform(get("/api/v1/pedidos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    @DisplayName("shouldReturnNoContentWhenOrdersDoNotExist")
    void shouldReturnNoContentWhenOrdersDoNotExist() throws Exception {
        // Arrange
        when(pedidoService.listarPedidos()).thenReturn(List.of());

        // Act and Assert
        mockMvc.perform(get("/api/v1/pedidos"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("shouldDeleteOrderSuccessfully")
    void shouldDeleteOrderSuccessfully() throws Exception {
        // Act and Assert
        mockMvc.perform(delete("/api/v1/pedidos/1"))
                .andExpect(status().isNoContent());

        verify(pedidoService).eliminarPedido(1);
    }

    @Test
    @DisplayName("shouldReturnNotFoundWhenOrderDoesNotExist")
    void shouldReturnNotFoundWhenOrderDoesNotExist() throws Exception {
        // Arrange
        when(pedidoService.obtenerPedido(99)).thenThrow(new RecursoNoEncontradoException("Pedido no encontrado"));

        // Act and Assert
        mockMvc.perform(get("/api/v1/pedidos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Pedido no encontrado"));
    }

    @Test
    @DisplayName("shouldReturnBadRequestWhenOrderRequestIsInvalid")
    void shouldReturnBadRequestWhenOrderRequestIsInvalid() throws Exception {
        // Arrange
        String requestInvalido = """
                {"productoId":0,"cantidad":0}
                """;

        // Act and Assert
        mockMvc.perform(post("/api/v1/pedidos")
                .contentType("application/json")
                .content(requestInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("productoId")));
    }

    @Test
    @DisplayName("shouldChangeOrderStatusWithPatchSuccessfully")
    void shouldChangeOrderStatusWithPatchSuccessfully() throws Exception {
        // Arrange
        PedidoResponse entregado = new PedidoResponse(
                1,
                1,
                2,
                "Manzana",
                3,
                LocalDateTime.of(2026, 6, 30, 10, 0),
                "ENTREGADO",
                3600.0
        );
        when(pedidoService.cambiarEstado(1, EstadoPedido.ENTREGADO)).thenReturn(entregado);

        // Act and Assert
        mockMvc.perform(patch("/api/v1/pedidos/1/estado")
                        .contentType("application/json")
                        .content("""
                                {"estado":"ENTREGADO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENTREGADO"));

        verify(pedidoService).cambiarEstado(1, EstadoPedido.ENTREGADO);
    }

    @Test
    @DisplayName("shouldAcceptCancelledStatusAndCallService")
    void shouldAcceptCancelledStatusAndCallService() throws Exception {
        // Arrange
        PedidoResponse cancelado = new PedidoResponse(
                1,
                1,
                2,
                "Manzana",
                3,
                LocalDateTime.of(2026, 6, 30, 10, 0),
                "CANCELADO",
                3600.0
        );
        when(pedidoService.cambiarEstado(1, EstadoPedido.CANCELADO)).thenReturn(cancelado);

        // Act and Assert
        mockMvc.perform(patch("/api/v1/pedidos/1/estado")
                        .contentType("application/json")
                        .content("""
                                {"estado":"CANCELADO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADO"));

        verify(pedidoService).cambiarEstado(1, EstadoPedido.CANCELADO);
    }

    @Test
    @DisplayName("shouldReturnBadRequestWhenStatusDoesNotExist")
    void shouldReturnBadRequestWhenStatusDoesNotExist() throws Exception {
        assertInvalidStatusRequest("""
                {"estado":"DEVUELTO"}
                """);
    }

    @Test
    @DisplayName("shouldReturnBadRequestWhenStatusIsLowercase")
    void shouldReturnBadRequestWhenStatusIsLowercase() throws Exception {
        assertInvalidStatusRequest("""
                {"estado":"cancelado"}
                """);
    }

    @Test
    @DisplayName("shouldReturnBadRequestWhenStatusHasSpaces")
    void shouldReturnBadRequestWhenStatusHasSpaces() throws Exception {
        assertInvalidStatusRequest("""
                {"estado":" CANCELADO "}
                """);
    }

    @Test
    @DisplayName("shouldReturnBadRequestWhenStatusIsEmpty")
    void shouldReturnBadRequestWhenStatusIsEmpty() throws Exception {
        assertInvalidStatusRequest("""
                {"estado":""}
                """);
    }

    @Test
    @DisplayName("shouldReturnBadRequestWhenStatusIsMissing")
    void shouldReturnBadRequestWhenStatusIsMissing() throws Exception {
        mockMvc.perform(patch("/api/v1/pedidos/1/estado")
                        .contentType("application/json")
                        .content("""
                                {}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("estado")));

        verify(pedidoService, never()).cambiarEstado(any(), any());
    }

    private PedidoResponse pedidoResponse(Integer id) {
        return new PedidoResponse(
                id,
                1,
                2,
                "Manzana",
                3,
                LocalDateTime.of(2026, 6, 30, 10, 0),
                "PENDIENTE",
                3600.0
        );
    }

    private void assertInvalidStatusRequest(String content) throws Exception {
        mockMvc.perform(patch("/api/v1/pedidos/1/estado")
                        .contentType("application/json")
                        .content(content))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("estado")));

        verify(pedidoService, never()).cambiarEstado(any(), any());
    }
}
