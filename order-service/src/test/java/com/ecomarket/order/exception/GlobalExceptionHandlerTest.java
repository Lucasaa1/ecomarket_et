package com.ecomarket.order.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import feign.FeignException;
import feign.Request;
import feign.Response;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import jakarta.validation.Valid;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import com.ecomarket.order.dto.PedidoRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("shouldHandleDomainExceptions")
    void shouldHandleDomainExceptions() {
        assertResponse(handler.manejarNoEncontrado(new RecursoNoEncontradoException("Pedido no encontrado")),
                HttpStatus.NOT_FOUND, "Pedido no encontrado");
        assertResponse(handler.manejarStockInsuficiente(new StockInsuficienteException("Stock insuficiente")),
                HttpStatus.CONFLICT, "Stock insuficiente");
        assertResponse(handler.manejarServicioRemoto(new ServicioRemotoException("Catalogo caido")),
                HttpStatus.BAD_GATEWAY, "Catalogo caido");
        assertResponse(handler.manejarSolicitudInvalida(new IllegalArgumentException("Solicitud invalida")),
                HttpStatus.BAD_REQUEST, "Solicitud invalida");
    }

    @Test
    @DisplayName("shouldHandleSecurityExceptions")
    void shouldHandleSecurityExceptions() {
        assertResponse(handler.manejarNoAutenticado(new BadCredentialsException("bad credentials")),
                HttpStatus.UNAUTHORIZED, "No autenticado");
        assertResponse(handler.manejarAccesoDenegado(new AccessDeniedException("denied")),
                HttpStatus.FORBIDDEN, "Acceso denegado");
    }

    @Test
    @DisplayName("shouldHandleRemoteNotFound")
    void shouldHandleRemoteNotFound() {
        assertResponse(handler.manejarProductoRemotoNoEncontrado((FeignException.NotFound) feignException(404)),
                HttpStatus.NOT_FOUND, "Producto no encontrado");
    }

    @Test
    @DisplayName("shouldHandleBeanValidationErrors")
    void shouldHandleBeanValidationErrors() throws NoSuchMethodException {
        // Arrange
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "pedidoRequest");
        bindingResult.addError(new FieldError("pedidoRequest", "cantidad", "La cantidad debe ser al menos 1"));
        Method method = GlobalExceptionHandlerTest.class.getDeclaredMethod("validar", PedidoRequest.class);
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(new MethodParameter(method, 0), bindingResult);

        // Act
        ResponseEntity<ErrorResponse> response = handler.manejarValidaciones(exception);

        // Assert
        assertResponse(response, HttpStatus.BAD_REQUEST, "cantidad: La cantidad debe ser al menos 1");
    }

    @Test
    @DisplayName("shouldHandleConstraintViolationErrors")
    void shouldHandleConstraintViolationErrors() {
        // Arrange
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("id");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("El id debe ser mayor que 0");
        ConstraintViolationException exception = new ConstraintViolationException(Set.of(violation));

        // Act
        ResponseEntity<ErrorResponse> response = handler.manejarValidacionesParametros(exception);

        // Assert
        assertResponse(response, HttpStatus.BAD_REQUEST, "id: El id debe ser mayor que 0");
    }

    @Test
    @DisplayName("shouldHandleGenericError")
    void shouldHandleGenericError() {
        assertResponse(handler.manejarErrorGeneral(new RuntimeException("boom")),
                HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor");
    }

    private void assertResponse(ResponseEntity<ErrorResponse> response, HttpStatus status, String message) {
        assertEquals(status, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(status.value(), response.getBody().status());
        assertEquals(message, response.getBody().mensaje());
        assertNotNull(response.getBody().timestamp());
    }

    private FeignException feignException(int status) {
        Request request = Request.create(
                Request.HttpMethod.GET,
                "/api/v1/productos/1",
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

    @SuppressWarnings("unused")
    private void validar(@Valid PedidoRequest request) {
    }
}
