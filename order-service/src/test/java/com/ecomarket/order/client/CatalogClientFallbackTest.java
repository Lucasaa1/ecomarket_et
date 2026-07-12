package com.ecomarket.order.client;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ecomarket.order.dto.InventarioRequest;
import com.ecomarket.order.exception.ServicioRemotoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CatalogClientFallbackTest {

    private final CatalogClientFallback fallback = new CatalogClientFallback();

    @Test
    @DisplayName("shouldThrowRemoteServiceExceptionWhenCatalogIsUnavailable")
    void shouldThrowRemoteServiceExceptionWhenCatalogIsUnavailable() {
        assertThrows(ServicioRemotoException.class, () -> fallback.obtenerProducto(1));
        assertThrows(ServicioRemotoException.class, () -> fallback.descontarStock(1, new InventarioRequest(1)));
        assertThrows(ServicioRemotoException.class, () -> fallback.restaurarStock(1, new InventarioRequest(1)));
    }
}
