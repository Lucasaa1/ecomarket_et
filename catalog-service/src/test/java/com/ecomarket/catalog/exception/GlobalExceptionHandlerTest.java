package com.ecomarket.catalog.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ecomarket.catalog.dto.CategoriaRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import jakarta.validation.Valid;
import java.lang.reflect.Method;
import java.util.Set;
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
    @DisplayName("shouldHandleCatalogDomainExceptions")
    void shouldHandleCatalogDomainExceptions() {
        assertResponse(handler.manejarNoEncontrado(new RecursoNoEncontradoException("Producto no encontrado")),
                HttpStatus.NOT_FOUND, "Producto no encontrado");
        assertResponse(handler.manejarDuplicado(new RecursoDuplicadoException("Ya existe una categoria con ese nombre")),
                HttpStatus.CONFLICT, "Ya existe una categoria con ese nombre");
        assertResponse(handler.manejarStockInsuficiente(new StockInsuficienteException("Stock insuficiente")),
                HttpStatus.CONFLICT, "Stock insuficiente");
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
    @DisplayName("shouldHandleBeanValidationErrors")
    void shouldHandleBeanValidationErrors() throws NoSuchMethodException {
        // Arrange
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "categoriaRequest");
        bindingResult.addError(new FieldError("categoriaRequest", "nombre", "El nombre es obligatorio"));
        Method method = GlobalExceptionHandlerTest.class.getDeclaredMethod("validar", CategoriaRequest.class);
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(new MethodParameter(method, 0), bindingResult);

        // Act
        ResponseEntity<ErrorResponse> response = handler.manejarValidaciones(exception);

        // Assert
        assertResponse(response, HttpStatus.BAD_REQUEST, "nombre: El nombre es obligatorio");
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

    @SuppressWarnings("unused")
    private void validar(@Valid CategoriaRequest request) {
    }
}
