package com.ecomarket.catalog.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecomarket.catalog.dto.ProductoResponse;
import com.ecomarket.catalog.exception.GlobalExceptionHandler;
import com.ecomarket.catalog.exception.RecursoNoEncontradoException;
import com.ecomarket.catalog.service.ProductoService;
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
import org.springframework.web.filter.ForwardedHeaderFilter;

@ExtendWith(MockitoExtension.class)
class ProductoControllerTest {

    @Mock
    private ProductoService productoService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new ProductoController(productoService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .addFilters(new ForwardedHeaderFilter())
                .build();
    }

    @Test
    @DisplayName("shouldCreateProductSuccessfully")
    void shouldCreateProductSuccessfully() throws Exception {
        // Arrange
        when(productoService.crearProducto(any()))
                .thenReturn(new ProductoResponse(1, "Manzana", "Manzana organica", 1200.0, 10, 1));

        // Act and Assert
        mockMvc.perform(post("/api/v1/productos")
                        .contentType("application/json")
                        .content("""
                                {"nombre":"Manzana","descripcion":"Manzana organica","precio":1200.0,"stock":10,"categoriaId":1}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Manzana"));
    }

    @Test
    @DisplayName("shouldListProductsSuccessfully")
    void shouldListProductsSuccessfully() throws Exception {
        // Arrange
        when(productoService.listarProductos())
                .thenReturn(List.of(new ProductoResponse(1, "Manzana", "Manzana organica", 1200.0, 10, 1)));

        // Act and Assert
        mockMvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0]._links.self.href", containsString("/api/v1/productos/1")))
                .andExpect(jsonPath("$[0]._links.delete.href", containsString("/api/v1/productos/1")));
    }

    @Test
    @DisplayName("shouldReturnNoContentWhenProductsDoNotExist")
    void shouldReturnNoContentWhenProductsDoNotExist() throws Exception {
        // Arrange
        when(productoService.listarProductos()).thenReturn(List.of());

        // Act and Assert
        mockMvc.perform(get("/api/v1/productos"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("shouldGetProductWithSelfLink")
    void shouldGetProductWithSelfLink() throws Exception {
        // Arrange
        when(productoService.obtenerProducto(1))
                .thenReturn(new ProductoResponse(1, "Manzana", "Manzana organica", 1200.0, 10, 1));

        // Act and Assert
        mockMvc.perform(get("/api/v1/productos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$._links.self.href", containsString("/api/v1/productos/1")));
    }

    @Test
    @DisplayName("shouldBuildProductLinksFromForwardedGatewayHeaders")
    void shouldBuildProductLinksFromForwardedGatewayHeaders() throws Exception {
        // Arrange
        when(productoService.obtenerProducto(1))
                .thenReturn(new ProductoResponse(1, "Manzana", "Manzana organica", 1200.0, 10, 1));

        // Act and Assert
        mockMvc.perform(get("/api/v1/productos/1")
                        .header("X-Forwarded-Host", "localhost:8083")
                        .header("X-Forwarded-Proto", "http"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost:8083/api/v1/productos/1"));
    }

    @Test
    @DisplayName("shouldUpdateProductSuccessfullyWithoutHateoasLinks")
    void shouldUpdateProductSuccessfullyWithoutHateoasLinks() throws Exception {
        // Arrange
        when(productoService.actualizarProducto(any(), any()))
                .thenReturn(new ProductoResponse(1, "Pera", "Pera organica", 1500.0, 8, 1));

        // Act and Assert
        mockMvc.perform(put("/api/v1/productos/1")
                        .contentType("application/json")
                        .content("""
                                {"nombre":"Pera","descripcion":"Pera organica","precio":1500.0,"stock":8,"categoriaId":1}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Pera"))
                .andExpect(jsonPath("$._links").doesNotExist());
    }

    @Test
    @DisplayName("shouldDeleteProductSuccessfully")
    void shouldDeleteProductSuccessfully() throws Exception {
        // Act and Assert
        mockMvc.perform(delete("/api/v1/productos/1"))
                .andExpect(status().isNoContent());

        verify(productoService).eliminarProducto(1);
    }

    @Test
    @DisplayName("shouldReturnNotFoundWhenProductDoesNotExist")
    void shouldReturnNotFoundWhenProductDoesNotExist() throws Exception {
        // Arrange
        when(productoService.obtenerProducto(99)).thenThrow(new RecursoNoEncontradoException("Producto no encontrado"));

        // Act and Assert
        mockMvc.perform(get("/api/v1/productos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Producto no encontrado"));
    }

    @Test
    @DisplayName("shouldReturnBadRequestWhenProductRequestIsInvalid")
    void shouldReturnBadRequestWhenProductRequestIsInvalid() throws Exception {
        // Arrange
        String requestInvalido = """
                {"nombre":"","descripcion":"corta","precio":0,"stock":-1,"categoriaId":0}
                """;

        // Act and Assert
        mockMvc.perform(post("/api/v1/productos")
                        .contentType("application/json")
                        .content(requestInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("nombre")));
    }
}
