package com.ecomarket.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;

@SpringBootTest
class ApiGatewayApplicationTest {

    private final Environment environment;

    @Autowired
    ApiGatewayApplicationTest(Environment environment) {
        this.environment = environment;
    }

    @Test
    void shouldExposeVersionedRoutes() {
        assertThat(environment.getProperty("spring.cloud.gateway.server.webflux.routes[0].predicates[0]"))
                .contains("/api/v1/auth/**", "/api/v1/usuarios/**");
        assertThat(environment.getProperty("spring.cloud.gateway.server.webflux.routes[1].predicates[0]"))
                .contains("/api/v1/productos/**", "/api/v1/categorias/**");
        assertThat(environment.getProperty("spring.cloud.gateway.server.webflux.routes[2].predicates[0]"))
                .contains("/api/v1/pedidos/**");
    }

    @Test
    void shouldRouteCatalogAndOrdersWithoutCycles() {
        assertThat(environment.getProperty("spring.cloud.gateway.server.webflux.routes[1].id"))
                .isEqualTo("catalog-service");
        assertThat(environment.getProperty("spring.cloud.gateway.server.webflux.routes[1].uri"))
                .isEqualTo("http://localhost:8081");
        assertThat(environment.getProperty("spring.cloud.gateway.server.webflux.routes[2].id"))
                .isEqualTo("order-service");
        assertThat(environment.getProperty("spring.cloud.gateway.server.webflux.routes[2].uri"))
                .isEqualTo("http://localhost:8082");
    }
}
