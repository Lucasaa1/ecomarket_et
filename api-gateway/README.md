# EcoMarket SPA - api-gateway

API Gateway para centralizar el acceso a los microservicios de EcoMarket.

## Ejecutar

```bash
mvn spring-boot:run
```

El gateway inicia en `http://localhost:8083`.

## Rutas

```http
/api/v1/auth/**       -> http://localhost:8080
/api/v1/usuarios/**   -> http://localhost:8080
/api/v1/productos/**  -> http://localhost:8081
/api/v1/categorias/** -> http://localhost:8081
/api/v1/pedidos/**    -> http://localhost:8082
```

El gateway no reemplaza la seguridad JWT de los microservicios; reenvia las solicitudes conservando los headers HTTP.
