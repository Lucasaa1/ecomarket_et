package com.ecomarket.order.client;

import com.ecomarket.order.dto.InventarioRequest;
import com.ecomarket.order.dto.ProductoDTO;
import com.ecomarket.order.exception.ServicioRemotoException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class CatalogClientFallback implements CatalogClient {

    @Override
    public ProductoDTO obtenerProducto(Integer id) {
        log.error("Fallback activado al obtener producto {} desde catalog-service", id);
        throw new ServicioRemotoException("Catalogo no disponible para consultar productos");
    }

    @Override
    public ProductoDTO descontarStock(Integer id, InventarioRequest request) {
        log.error("Fallback activado al descontar stock del producto {} desde catalog-service", id);
        throw new ServicioRemotoException("Catalogo no disponible para descontar stock");
    }

    @Override
    public ProductoDTO restaurarStock(Integer id, InventarioRequest request) {
        log.error("Fallback activado al restaurar stock del producto {} desde catalog-service", id);
        throw new ServicioRemotoException("Catalogo no disponible para restaurar stock");
    }
}
