# EcoMarket SPA - order-service

Microservicio de pedidos para EcoMarket SPA.

## Ejecutar

Primero levanta `catalog-service` en el puerto `8081`.

```bash
mvn spring-boot:run
```

El servicio inicia en `http://localhost:8082` y usa SQLite en `pedidos.db`.

## Comunicacion

`order-service` usa OpenFeign mediante `CatalogClient` para consumir:

```http
GET http://localhost:8081/api/v1/productos/{id}
```

Antes de crear un pedido valida que el producto exista y tenga stock suficiente.

## Endpoints

```http
POST /api/v1/pedidos
GET /api/v1/pedidos
GET /api/v1/pedidos/{id}
DELETE /api/v1/pedidos/{id}
PATCH /api/v1/pedidos/{id}/estado
```

## Resiliencia

`order-service` usa OpenFeign con timeouts, circuit breaker y fallback para responder con error controlado `502` cuando `catalog-service` no responde.

## Cobertura

```bash
mvn verify
```

El reporte JaCoCo se genera en `target/site/jacoco`.

## Arbol

```text
order-service/
|-- pom.xml
|-- README.md
`-- src/
    `-- main/
        |-- java/com/ecomarket/order/
        |   |-- OrderServiceApplication.java
        |   |-- client/
        |   |   `-- CatalogClient.java
        |   |-- config/
        |   |   |-- DataInitializer.java
        |   |   `-- SecurityConfig.java
        |   |-- controller/
        |   |   `-- PedidoController.java
        |   |-- dto/
        |   |   |-- EstadoPedidoRequest.java
        |   |   |-- PedidoRequest.java
        |   |   |-- PedidoResponse.java
        |   |   `-- ProductoDTO.java
        |   |-- exception/
        |   |   |-- ErrorResponse.java
        |   |   |-- GlobalExceptionHandler.java
        |   |   |-- RecursoNoEncontradoException.java
        |   |   `-- StockInsuficienteException.java
        |   |-- model/
        |   |   `-- Pedido.java
        |   |-- repository/
        |   |   `-- PedidoRepository.java
        |   `-- service/
        |       `-- PedidoService.java
        `-- resources/
            |-- application.properties
            `-- db/migration/
                `-- V1__crear_tabla_pedidos.sql
```
