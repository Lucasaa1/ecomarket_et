package com.ecomarket.order.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import feign.Logger;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import java.lang.reflect.Method;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

class CatalogClientConfigTest {

    private final CatalogClientConfig config = new CatalogClientConfig();

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    @DisplayName("shouldUseBasicFeignLoggerLevel")
    void shouldUseBasicFeignLoggerLevel() {
        assertEquals(Logger.Level.BASIC, config.feignLoggerLevel());
    }

    @Test
    @DisplayName("shouldUseGatewayBaseUrlPropertyAndCatalogRoutes")
    void shouldUseGatewayBaseUrlPropertyAndCatalogRoutes() throws NoSuchMethodException {
        FeignClient feignClient = CatalogClient.class.getAnnotation(FeignClient.class);
        Method obtenerProducto = CatalogClient.class.getMethod("obtenerProducto", Integer.class);
        Method descontarStock = CatalogClient.class.getMethod("descontarStock", Integer.class, com.ecomarket.order.dto.InventarioRequest.class);
        Method restaurarStock = CatalogClient.class.getMethod("restaurarStock", Integer.class, com.ecomarket.order.dto.InventarioRequest.class);

        assertEquals("${catalog.service.url}", feignClient.url());
        assertEquals(CatalogClientFallbackFactory.class, feignClient.fallbackFactory());
        assertEquals("/api/v1/productos/{id}", obtenerProducto.getAnnotation(GetMapping.class).value()[0]);
        assertEquals("/api/v1/productos/{id}/stock/descontar", descontarStock.getAnnotation(PostMapping.class).value()[0]);
        assertEquals("/api/v1/productos/{id}/stock/restaurar", restaurarStock.getAnnotation(PostMapping.class).value()[0]);
    }

    @Test
    @DisplayName("shouldPropagateAuthorizationHeader")
    void shouldPropagateAuthorizationHeader() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        RequestTemplate template = new RequestTemplate();
        template.method("GET");
        template.uri("/api/v1/productos/1");
        RequestInterceptor interceptor = config.catalogClientRequestLogger();

        // Act
        interceptor.apply(template);

        // Assert
        assertTrue(template.headers().get("Authorization").contains("Bearer token"));
    }

    @Test
    @DisplayName("shouldNotPropagateBlankAuthorizationHeader")
    void shouldNotPropagateBlankAuthorizationHeader() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", " ");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        RequestTemplate template = new RequestTemplate();
        template.method("GET");
        template.uri("/api/v1/productos/1");

        // Act
        config.catalogClientRequestLogger().apply(template);

        // Assert
        assertTrue(template.headers().getOrDefault("Authorization", java.util.List.of()).isEmpty());
    }

    @Test
    @DisplayName("shouldWorkWithoutServletRequest")
    void shouldWorkWithoutServletRequest() {
        // Arrange
        RequestContextHolder.resetRequestAttributes();
        RequestTemplate template = new RequestTemplate();
        template.method("GET");
        template.uri("/api/v1/productos/1");

        // Act
        config.catalogClientRequestLogger().apply(template);

        // Assert
        assertTrue(template.headers().isEmpty());
    }
}
