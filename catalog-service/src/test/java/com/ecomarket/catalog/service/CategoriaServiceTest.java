package com.ecomarket.catalog.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecomarket.catalog.dto.CategoriaRequest;
import com.ecomarket.catalog.dto.CategoriaResponse;
import com.ecomarket.catalog.exception.RecursoDuplicadoException;
import com.ecomarket.catalog.exception.RecursoNoEncontradoException;
import com.ecomarket.catalog.model.Categoria;
import com.ecomarket.catalog.repository.CategoriaRepository;
import com.ecomarket.catalog.repository.ProductoRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    @Test
    @DisplayName("shouldCreateCategorySuccessfully")
    void shouldCreateCategorySuccessfully() {
        // Arrange
        CategoriaRequest request = new CategoriaRequest("  Frutas  ");
        when(categoriaRepository.findByNombreIgnoreCase("Frutas")).thenReturn(Optional.empty());
        when(categoriaRepository.save(any(Categoria.class))).thenReturn(categoria(1, "Frutas"));

        // Act
        CategoriaResponse response = categoriaService.crearCategoria(request);

        // Assert
        assertEquals(1, response.id());
        assertEquals("Frutas", response.nombre());
    }

    @Test
    @DisplayName("shouldListCategoriesSuccessfully")
    void shouldListCategoriesSuccessfully() {
        // Arrange
        when(categoriaRepository.findAll()).thenReturn(List.of(categoria(1, "Frutas"), categoria(2, "Verduras")));

        // Act
        List<CategoriaResponse> response = categoriaService.listarCategorias();

        // Assert
        assertEquals(2, response.size());
        assertEquals("Verduras", response.get(1).nombre());
    }

    @Test
    @DisplayName("shouldReturnCategoryById")
    void shouldReturnCategoryById() {
        // Arrange
        when(categoriaRepository.findById(1)).thenReturn(Optional.of(categoria(1, "Frutas")));

        // Act
        CategoriaResponse response = categoriaService.obtenerCategoria(1);

        // Assert
        assertEquals(1, response.id());
        assertEquals("Frutas", response.nombre());
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenCategoryDoesNotExist")
    void shouldThrowExceptionWhenCategoryDoesNotExist() {
        // Arrange
        when(categoriaRepository.findById(99)).thenReturn(Optional.empty());

        // Act
        RecursoNoEncontradoException exception = assertThrows(
                RecursoNoEncontradoException.class,
                () -> categoriaService.obtenerCategoria(99)
        );

        // Assert
        assertEquals("Categoria no encontrada", exception.getMessage());
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenCategoryNameAlreadyExists")
    void shouldThrowExceptionWhenCategoryNameAlreadyExists() {
        // Arrange
        CategoriaRequest request = new CategoriaRequest("Frutas");
        when(categoriaRepository.findByNombreIgnoreCase("Frutas")).thenReturn(Optional.of(categoria(1, "Frutas")));

        // Act
        RecursoDuplicadoException exception = assertThrows(
                RecursoDuplicadoException.class,
                () -> categoriaService.crearCategoria(request)
        );

        // Assert
        assertEquals("Ya existe una categoria con ese nombre", exception.getMessage());
        verify(categoriaRepository, never()).save(any(Categoria.class));
    }

    @Test
    @DisplayName("shouldDeleteCategorySuccessfully")
    void shouldDeleteCategorySuccessfully() {
        // Arrange
        Categoria categoria = categoria(1, "Frutas");
        when(categoriaRepository.findById(1)).thenReturn(Optional.of(categoria));
        when(productoRepository.existsByCategoriaId(1)).thenReturn(false);

        // Act
        categoriaService.eliminarCategoria(1);

        // Assert
        verify(categoriaRepository).delete(categoria);
    }

    @Test
    @DisplayName("shouldUpdateCategorySuccessfullyWhenNameIsSameCategory")
    void shouldUpdateCategorySuccessfullyWhenNameIsSameCategory() {
        // Arrange
        Categoria categoria = categoria(1, "Frutas");
        CategoriaRequest request = new CategoriaRequest(" Frutas Premium ");
        when(categoriaRepository.findById(1)).thenReturn(Optional.of(categoria));
        when(categoriaRepository.findByNombreIgnoreCase("Frutas Premium")).thenReturn(Optional.empty());
        when(categoriaRepository.save(categoria)).thenReturn(categoria);

        // Act
        CategoriaResponse response = categoriaService.actualizarCategoria(1, request);

        // Assert
        assertEquals(1, response.id());
        assertEquals("Frutas Premium", response.nombre());
    }

    @Test
    @DisplayName("shouldAllowUpdateCategoryWhenFoundNameBelongsToSameCategory")
    void shouldAllowUpdateCategoryWhenFoundNameBelongsToSameCategory() {
        // Arrange
        Categoria categoria = categoria(1, "Frutas");
        CategoriaRequest request = new CategoriaRequest("Frutas");
        when(categoriaRepository.findById(1)).thenReturn(Optional.of(categoria));
        when(categoriaRepository.findByNombreIgnoreCase("Frutas")).thenReturn(Optional.of(categoria));
        when(categoriaRepository.save(categoria)).thenReturn(categoria);

        // Act
        CategoriaResponse response = categoriaService.actualizarCategoria(1, request);

        // Assert
        assertEquals("Frutas", response.nombre());
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenUpdatingCategoryToDuplicatedName")
    void shouldThrowExceptionWhenUpdatingCategoryToDuplicatedName() {
        // Arrange
        Categoria categoria = categoria(1, "Frutas");
        Categoria existente = categoria(2, "Verduras");
        CategoriaRequest request = new CategoriaRequest("Verduras");
        when(categoriaRepository.findById(1)).thenReturn(Optional.of(categoria));
        when(categoriaRepository.findByNombreIgnoreCase("Verduras")).thenReturn(Optional.of(existente));

        // Act
        RecursoDuplicadoException exception = assertThrows(
                RecursoDuplicadoException.class,
                () -> categoriaService.actualizarCategoria(1, request)
        );

        // Assert
        assertEquals("Ya existe una categoria con ese nombre", exception.getMessage());
        verify(categoriaRepository, never()).save(any(Categoria.class));
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenDeletingCategoryWithProducts")
    void shouldThrowExceptionWhenDeletingCategoryWithProducts() {
        // Arrange
        Categoria categoria = categoria(1, "Frutas");
        when(categoriaRepository.findById(1)).thenReturn(Optional.of(categoria));
        when(productoRepository.existsByCategoriaId(1)).thenReturn(true);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> categoriaService.eliminarCategoria(1)
        );

        // Assert
        assertEquals("No se puede eliminar una categoria con productos asociados", exception.getMessage());
        verify(categoriaRepository, never()).delete(any(Categoria.class));
    }

    @Test
    @DisplayName("shouldMapCategoryResponseDirectly")
    void shouldMapCategoryResponseDirectly() {
        // Act
        CategoriaResponse response = categoriaService.mapearRespuesta(categoria(3, "Congelados"));

        // Assert
        assertEquals(3, response.id());
        assertEquals("Congelados", response.nombre());
    }

    private Categoria categoria(Integer id, String nombre) {
        return Categoria.builder().id(id).nombre(nombre).build();
    }
}
