package com.ecomarket.auth.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecomarket.auth.dto.UsuarioResponse;
import com.ecomarket.auth.exception.GlobalExceptionHandler;
import com.ecomarket.auth.exception.RecursoNoEncontradoException;
import com.ecomarket.auth.service.UsuarioService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class UsuarioControllerTest {

    @Mock
    private UsuarioService usuarioService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new UsuarioController(usuarioService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("shouldListUsersSuccessfullyWithoutHateoasLinks")
    void shouldListUsersSuccessfullyWithoutHateoasLinks() throws Exception {
        // Arrange
        when(usuarioService.listarUsuarios()).thenReturn(List.of(new UsuarioResponse(1, "Ana", "ana@mail.com", "CLIENTE")));

        // Act and Assert
        mockMvc.perform(get("/api/v1/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0]._links").doesNotExist());
    }

    @Test
    @DisplayName("shouldReturnNoContentWhenUsersDoNotExist")
    void shouldReturnNoContentWhenUsersDoNotExist() throws Exception {
        // Arrange
        when(usuarioService.listarUsuarios()).thenReturn(List.of());

        // Act and Assert
        mockMvc.perform(get("/api/v1/usuarios"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("shouldGetUserSuccessfullyWithoutHateoasLinks")
    void shouldGetUserSuccessfullyWithoutHateoasLinks() throws Exception {
        // Arrange
        when(usuarioService.obtenerUsuarioPorId(1)).thenReturn(new UsuarioResponse(1, "Ana", "ana@mail.com", "CLIENTE"));

        // Act and Assert
        mockMvc.perform(get("/api/v1/usuarios/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("ana@mail.com"))
                .andExpect(jsonPath("$._links").doesNotExist());
    }

    @Test
    @DisplayName("shouldReturnNotFoundWhenUserDoesNotExist")
    void shouldReturnNotFoundWhenUserDoesNotExist() throws Exception {
        // Arrange
        when(usuarioService.obtenerUsuarioPorId(99)).thenThrow(new RecursoNoEncontradoException("Usuario no encontrado"));

        // Act and Assert
        mockMvc.perform(get("/api/v1/usuarios/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Usuario no encontrado"));
    }

    @Test
    @DisplayName("shouldDeleteUserSuccessfully")
    void shouldDeleteUserSuccessfully() throws Exception {
        // Act and Assert
        mockMvc.perform(delete("/api/v1/usuarios/1"))
                .andExpect(status().isNoContent());

        verify(usuarioService).eliminarUsuario(1);
    }

    @Test
    @DisplayName("shouldUpdateUserSuccessfully")
    void shouldUpdateUserSuccessfully() throws Exception {
        // Arrange
        when(usuarioService.actualizarUsuario(any(), any()))
                .thenReturn(new UsuarioResponse(1, "Ana Silva", "ana.silva@mail.com", "ADMIN"));

        // Act and Assert
        mockMvc.perform(put("/api/v1/usuarios/1")
                        .contentType("application/json")
                        .content("""
                                {"nombre":"Ana Silva","correo":"ana.silva@mail.com","rol":"ADMIN"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("ana.silva@mail.com"))
                .andExpect(jsonPath("$.rol").value("ADMIN"));
    }
}
