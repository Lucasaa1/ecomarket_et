package com.ecomarket.catalog.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.hamcrest.Matchers.containsString;

import com.ecomarket.catalog.dto.CategoriaResponse;
import com.ecomarket.catalog.exception.GlobalExceptionHandler;
import com.ecomarket.catalog.exception.RecursoDuplicadoException;
import com.ecomarket.catalog.service.CategoriaService;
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
class CategoriaControllerTest {

    @Mock
    private CategoriaService categoriaService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new CategoriaController(categoriaService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .addFilters(new ForwardedHeaderFilter())
                .build();
    }

    @Test
    @DisplayName("shouldCreateCategorySuccessfully")
    void shouldCreateCategorySuccessfully() throws Exception {
        // Arrange
        when(categoriaService.crearCategoria(any())).thenReturn(new CategoriaResponse(1, "Frutas"));

        // Act and Assert
        mockMvc.perform(post("/api/v1/categorias")
                        .contentType("application/json")
                        .content("""
                                {"nombre":"Frutas"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Frutas"));
    }

    @Test
    @DisplayName("shouldListCategoriesSuccessfully")
    void shouldListCategoriesSuccessfully() throws Exception {
        // Arrange
        when(categoriaService.listarCategorias()).thenReturn(List.of(new CategoriaResponse(1, "Frutas")));

        // Act and Assert
        mockMvc.perform(get("/api/v1/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Frutas"))
                .andExpect(jsonPath("$[0]._links.self.href", containsString("/api/v1/categorias/1")))
                .andExpect(jsonPath("$[0]._links.update.href", containsString("/api/v1/categorias/1")));
    }

    @Test
    @DisplayName("shouldReturnNoContentWhenCategoriesDoNotExist")
    void shouldReturnNoContentWhenCategoriesDoNotExist() throws Exception {
        // Arrange
        when(categoriaService.listarCategorias()).thenReturn(List.of());

        // Act and Assert
        mockMvc.perform(get("/api/v1/categorias"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("shouldGetCategoryWithSelfLink")
    void shouldGetCategoryWithSelfLink() throws Exception {
        // Arrange
        when(categoriaService.obtenerCategoria(1)).thenReturn(new CategoriaResponse(1, "Frutas"));

        // Act and Assert
        mockMvc.perform(get("/api/v1/categorias/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Frutas"))
                .andExpect(jsonPath("$._links.self.href", containsString("/api/v1/categorias/1")));
    }

    @Test
    @DisplayName("shouldBuildCategoryLinksFromForwardedGatewayHeaders")
    void shouldBuildCategoryLinksFromForwardedGatewayHeaders() throws Exception {
        // Arrange
        when(categoriaService.obtenerCategoria(1)).thenReturn(new CategoriaResponse(1, "Frutas"));

        // Act and Assert
        mockMvc.perform(get("/api/v1/categorias/1")
                        .header("X-Forwarded-Host", "localhost:8083")
                        .header("X-Forwarded-Proto", "http"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost:8083/api/v1/categorias/1"));
    }

    @Test
    @DisplayName("shouldUpdateCategorySuccessfullyWithoutHateoasLinks")
    void shouldUpdateCategorySuccessfullyWithoutHateoasLinks() throws Exception {
        // Arrange
        when(categoriaService.actualizarCategoria(any(), any())).thenReturn(new CategoriaResponse(1, "Verduras"));

        // Act and Assert
        mockMvc.perform(put("/api/v1/categorias/1")
                        .contentType("application/json")
                        .content("""
                                {"nombre":"Verduras"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Verduras"))
                .andExpect(jsonPath("$._links").doesNotExist());
    }

    @Test
    @DisplayName("shouldDeleteCategorySuccessfully")
    void shouldDeleteCategorySuccessfully() throws Exception {
        // Act and Assert
        mockMvc.perform(delete("/api/v1/categorias/1"))
                .andExpect(status().isNoContent());

        verify(categoriaService).eliminarCategoria(1);
    }

    @Test
    @DisplayName("shouldReturnConflictWhenCategoryAlreadyExists")
    void shouldReturnConflictWhenCategoryAlreadyExists() throws Exception {
        // Arrange
        when(categoriaService.crearCategoria(any()))
                .thenThrow(new RecursoDuplicadoException("Ya existe una categoria con ese nombre"));

        // Act and Assert
        mockMvc.perform(post("/api/v1/categorias")
                        .contentType("application/json")
                        .content("""
                                {"nombre":"Frutas"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe una categoria con ese nombre"));
    }
}
