package com.ecomarket.order.client;

import com.ecomarket.order.dto.InventarioRequest;
import com.ecomarket.order.dto.ProductoDTO;
import com.ecomarket.order.exception.ServicioRemotoException;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class CatalogClientFallbackFactory implements FallbackFactory<CatalogClient> {

    @Override
    public CatalogClient create(Throwable cause) {
        return new CatalogClient() {
            @Override
            public ProductoDTO obtenerProducto(Integer id) {
                throw manejarFallo("obtener producto " + id, cause);
            }

            @Override
            public ProductoDTO descontarStock(Integer id, InventarioRequest request) {
                throw manejarFallo("descontar stock del producto " + id, cause);
            }

            @Override
            public ProductoDTO restaurarStock(Integer id, InventarioRequest request) {
                throw manejarFallo("restaurar stock del producto " + id, cause);
            }
        };
    }

    private RuntimeException manejarFallo(String operacion, Throwable cause) {
        if (cause instanceof FeignException feignException && esErrorFuncional(feignException.status())) {
            log.warn("catalog-service respondio error funcional al {}. status={}", operacion, feignException.status());
            return feignException;
        }

        log.error("Fallback activado al {} desde catalog-service via API Gateway", operacion, cause);
        return new ServicioRemotoException("Catalogo no disponible para " + operacion);
    }

    private boolean esErrorFuncional(int status) {
        return status == 400 || status == 401 || status == 403 || status == 404 || status == 409;
    }
}
