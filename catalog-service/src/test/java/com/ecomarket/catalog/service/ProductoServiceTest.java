package com.ecomarket.catalog.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecomarket.catalog.dto.ProductoRequest;
import com.ecomarket.catalog.dto.ProductoResponse;
import com.ecomarket.catalog.exception.RecursoNoEncontradoException;
import com.ecomarket.catalog.exception.StockInsuficienteException;
import com.ecomarket.catalog.model.Categoria;
import com.ecomarket.catalog.model.Producto;
import com.ecomarket.catalog.repository.ProductoRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private CategoriaService categoriaService;

    @InjectMocks
    private ProductoService productoService;

    @Test
    @DisplayName("shouldCreateProductSuccessfully")
    void shouldCreateProductSuccessfully() {
        // Arrange
        ProductoRequest request = new ProductoRequest("  Manzana  ", "  Manzana organica  ", 1200.0, 10, 1);
        Categoria categoria = categoria(1, "Frutas");
        Producto guardado = producto(1, "Manzana", "Manzana organica", 1200.0, 10, categoria);

        when(categoriaService.buscarCategoria(1)).thenReturn(categoria);
        when(productoRepository.save(any(Producto.class))).thenReturn(guardado);

        // Act
        ProductoResponse response = productoService.crearProducto(request);

        // Assert
        assertEquals(1, response.id());
        assertEquals("Manzana", response.nombre());
        assertEquals(1, response.categoriaId());
        ArgumentCaptor<Producto> captor = ArgumentCaptor.forClass(Producto.class);
        verify(productoRepository).save(captor.capture());
        assertEquals("Manzana", captor.getValue().getNombre());
    }

    @Test
    @DisplayName("shouldReturnProductById")
    void shouldReturnProductById() {
        // Arrange
        when(productoRepository.findById(1))
                .thenReturn(Optional.of(producto(1, "Manzana", "Manzana organica", 1200.0, 10, categoria(1, "Frutas"))));

        // Act
        ProductoResponse response = productoService.obtenerProducto(1);

        // Assert
        assertEquals(1, response.id());
        assertEquals("Manzana", response.nombre());
    }

    @Test
    @DisplayName("shouldUpdateProductSuccessfully")
    void shouldUpdateProductSuccessfully() {
        // Arrange
        ProductoRequest request = new ProductoRequest("Pera", "Pera organica", 900.0, 5, 2);
        Producto producto = producto(1, "Manzana", "Manzana organica", 1200.0, 10, categoria(1, "Frutas"));
        Categoria nuevaCategoria = categoria(2, "Verduras");

        when(categoriaService.buscarCategoria(2)).thenReturn(nuevaCategoria);
        when(productoRepository.findById(1)).thenReturn(Optional.of(producto));
        when(productoRepository.save(producto)).thenReturn(producto);

        // Act
        ProductoResponse response = productoService.actualizarProducto(1, request);

        // Assert
        assertEquals("Pera", response.nombre());
        assertEquals(900.0, response.precio());
        assertEquals(2, response.categoriaId());
    }

    @Test
    @DisplayName("shouldListProductsSuccessfully")
    void shouldListProductsSuccessfully() {
        // Arrange
        when(productoRepository.findAll()).thenReturn(List.of(
                producto(1, "Manzana", "Manzana organica", 1200.0, 10, categoria(1, "Frutas")),
                producto(2, "Lechuga", "Lechuga hidroponica", 900.0, 6, categoria(2, "Verduras"))
        ));

        // Act
        List<ProductoResponse> response = productoService.listarProductos();

        // Assert
        assertEquals(2, response.size());
        assertEquals("Lechuga", response.get(1).nombre());
        assertEquals(2, response.get(1).categoriaId());
    }

    @Test
    @DisplayName("shouldDeleteProductSuccessfully")
    void shouldDeleteProductSuccessfully() {
        // Arrange
        Producto producto = producto(1, "Manzana", "Manzana organica", 1200.0, 10, categoria(1, "Frutas"));
        when(productoRepository.findById(1)).thenReturn(Optional.of(producto));

        // Act
        productoService.eliminarProducto(1);

        // Assert
        verify(productoRepository).delete(producto);
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenProductDoesNotExist")
    void shouldThrowExceptionWhenProductDoesNotExist() {
        // Arrange
        when(productoRepository.findById(99)).thenReturn(Optional.empty());

        // Act
        RecursoNoEncontradoException exception = assertThrows(
                RecursoNoEncontradoException.class,
                () -> productoService.obtenerProducto(99)
        );

        // Assert
        assertEquals("Producto no encontrado", exception.getMessage());
    }

    @Test
    @DisplayName("shouldDiscountStockSuccessfully")
    void shouldDiscountStockSuccessfully() {
        // Arrange
        Producto producto = producto(1, "Manzana", "Manzana organica", 1200.0, 7, categoria(1, "Frutas"));
        when(productoRepository.existsById(1)).thenReturn(true);
        when(productoRepository.descontarStock(1, 3)).thenReturn(1);
        when(productoRepository.findById(1)).thenReturn(Optional.of(producto));

        // Act
        ProductoResponse response = productoService.descontarStock(1, 3);

        // Assert
        assertEquals(7, response.stock());
        verify(productoRepository).descontarStock(1, 3);
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenStockIsInsufficient")
    void shouldThrowExceptionWhenStockIsInsufficient() {
        // Arrange
        when(productoRepository.existsById(1)).thenReturn(true);
        when(productoRepository.descontarStock(1, 30)).thenReturn(0);

        // Act
        StockInsuficienteException exception = assertThrows(
                StockInsuficienteException.class,
                () -> productoService.descontarStock(1, 30)
        );

        // Assert
        assertEquals("Stock insuficiente para el producto solicitado", exception.getMessage());
        verify(productoRepository, never()).save(any(Producto.class));
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenDiscountingStockForMissingProduct")
    void shouldThrowExceptionWhenDiscountingStockForMissingProduct() {
        // Arrange
        when(productoRepository.existsById(99)).thenReturn(false);

        // Act
        RecursoNoEncontradoException exception = assertThrows(
                RecursoNoEncontradoException.class,
                () -> productoService.descontarStock(99, 1)
        );

        // Assert
        assertEquals("Producto no encontrado", exception.getMessage());
        verify(productoRepository, never()).descontarStock(any(), any());
    }

    @Test
    @DisplayName("shouldRestoreStockSuccessfully")
    void shouldRestoreStockSuccessfully() {
        // Arrange
        Producto producto = producto(1, "Manzana", "Manzana organica", 1200.0, 13, categoria(1, "Frutas"));
        when(productoRepository.existsById(1)).thenReturn(true);
        when(productoRepository.findById(1)).thenReturn(Optional.of(producto));

        // Act
        ProductoResponse response = productoService.restaurarStock(1, 3);

        // Assert
        assertEquals(13, response.stock());
        verify(productoRepository).restaurarStock(1, 3);
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenRestoringStockForMissingProduct")
    void shouldThrowExceptionWhenRestoringStockForMissingProduct() {
        // Arrange
        when(productoRepository.existsById(99)).thenReturn(false);

        // Act
        RecursoNoEncontradoException exception = assertThrows(
                RecursoNoEncontradoException.class,
                () -> productoService.restaurarStock(99, 1)
        );

        // Assert
        assertEquals("Producto no encontrado", exception.getMessage());
        verify(productoRepository, never()).restaurarStock(any(), any());
    }

    private Categoria categoria(Integer id, String nombre) {
        return Categoria.builder().id(id).nombre(nombre).build();
    }

    private Producto producto(Integer id, String nombre, String descripcion, Double precio, Integer stock, Categoria categoria) {
        return Producto.builder()
                .id(id)
                .nombre(nombre)
                .descripcion(descripcion)
                .precio(precio)
                .stock(stock)
                .categoria(categoria)
                .build();
    }
}
