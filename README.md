# EcoMarket Microservicios

Proyecto Spring Boot compuesto por:

- `auth-service` en `http://localhost:8080`
- `catalog-service` en `http://localhost:8081`
- `order-service` en `http://localhost:8082`
- `api-gateway` en `http://localhost:8083`
- `ecomarket-frontend` como frontend estatico

## Ejecucion local con Spring Boot

Levantar los servicios desde VS Code o Maven en este orden recomendado:

```bash
cd auth-service
mvn spring-boot:run

cd catalog-service
mvn spring-boot:run

cd order-service
mvn spring-boot:run

cd api-gateway
mvn spring-boot:run
```

El frontend estatico esta en `ecomarket-frontend/index.html` y consume los microservicios por `localhost`.
Para consumo de API desde clientes externos, usar preferentemente el API Gateway en `http://localhost:8083`.

## API

Las rutas versionadas se exponen bajo `/api/v1`. Usando el API Gateway, las rutas principales quedan disponibles desde `http://localhost:8083`.

```http
POST /api/v1/auth/register
POST /api/v1/auth/login
GET /api/v1/usuarios
GET /api/v1/productos
GET /api/v1/categorias
POST /api/v1/pedidos
PATCH /api/v1/pedidos/{id}/estado
```
