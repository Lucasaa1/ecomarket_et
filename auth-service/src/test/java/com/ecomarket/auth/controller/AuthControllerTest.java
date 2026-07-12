package com.ecomarket.auth.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecomarket.auth.dto.LoginResponse;
import com.ecomarket.auth.dto.UsuarioResponse;
import com.ecomarket.auth.exception.GlobalExceptionHandler;
import com.ecomarket.auth.exception.UsuarioYaExisteException;
import com.ecomarket.auth.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    @DisplayName("shouldRegisterUserSuccessfully")
    void shouldRegisterUserSuccessfully() throws Exception {
        // Arrange
        when(authService.registrar(any())).thenReturn(new UsuarioResponse(1, "Ana", "ana@mail.com", "CLIENTE"));

        // Act and Assert
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content("""
                                {"nombre":"Ana","correo":"ana@mail.com","password":"secret123","rol":"CLIENTE"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.correo").value("ana@mail.com"));
    }

    @Test
    @DisplayName("shouldLoginSuccessfully")
    void shouldLoginSuccessfully() throws Exception {
        // Arrange
        UsuarioResponse usuario = new UsuarioResponse(1, "Ana", "ana@mail.com", "CLIENTE");
        when(authService.login(any())).thenReturn(new LoginResponse("token", "Bearer", 3600000, usuario));

        // Act and Assert
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content("""
                                {"correo":"ana@mail.com","password":"secret123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token"))
                .andExpect(jsonPath("$.usuario.id").value(1));
    }

    @Test
    @DisplayName("shouldReturnConflictWhenUserAlreadyExists")
    void shouldReturnConflictWhenUserAlreadyExists() throws Exception {
        // Arrange
        when(authService.registrar(any())).thenThrow(new UsuarioYaExisteException("Ya existe un usuario con ese correo"));

        // Act and Assert
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content("""
                                {"nombre":"Ana","correo":"ana@mail.com","password":"secret123","rol":"CLIENTE"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un usuario con ese correo"));
    }

    @Test
    @DisplayName("shouldReturnBadRequestWhenRegisterRequestIsInvalid")
    void shouldReturnBadRequestWhenRegisterRequestIsInvalid() throws Exception {
        // Arrange
        String requestInvalido = """
                {"nombre":"","correo":"correo-invalido","password":"123","rol":"CLIENTE"}
                """;

        // Act and Assert
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(requestInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("correo")));
    }
}
