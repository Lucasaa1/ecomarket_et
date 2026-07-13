package com.ecomarket.order.client;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ecomarket.order.dto.InventarioRequest;
import com.ecomarket.order.exception.ServicioRemotoException;
import feign.FeignException;
import feign.Request;
import feign.Response;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CatalogClientFallbackFactoryTest {

    private final CatalogClientFallbackFactory fallbackFactory = new CatalogClientFallbackFactory();

    @Test
    @DisplayName("shouldPreserveFunctionalFeignErrors")
    void shouldPreserveFunctionalFeignErrors() {
        FeignException notFound = feignException(404);
        CatalogClient fallback = fallbackFactory.create(notFound);

        FeignException exception = assertThrows(FeignException.class, () -> fallback.obtenerProducto(99));

        assertSame(notFound, exception);
    }

    @Test
    @DisplayName("shouldReturnRemoteServiceExceptionForTechnicalFailures")
    void shouldReturnRemoteServiceExceptionForTechnicalFailures() {
        CatalogClient fallback = fallbackFactory.create(new IllegalStateException("gateway unavailable"));

        assertThrows(ServicioRemotoException.class, () -> fallback.obtenerProducto(1));
        assertThrows(ServicioRemotoException.class, () -> fallback.descontarStock(1, new InventarioRequest(1)));
        assertThrows(ServicioRemotoException.class, () -> fallback.restaurarStock(1, new InventarioRequest(1)));
    }

    private FeignException feignException(int status) {
        Request request = Request.create(
                Request.HttpMethod.GET,
                "/api/v1/productos/99",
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
