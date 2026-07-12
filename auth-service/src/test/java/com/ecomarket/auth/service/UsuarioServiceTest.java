package com.ecomarket.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

import com.ecomarket.auth.dto.UsuarioUpdateRequest;
import com.ecomarket.auth.dto.UsuarioResponse;
import com.ecomarket.auth.exception.RecursoNoEncontradoException;
import com.ecomarket.auth.exception.UsuarioYaExisteException;
import com.ecomarket.auth.model.Usuario;
import com.ecomarket.auth.repository.UsuarioRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private UsuarioService usuarioService;

    @Test
    @DisplayName("shouldListUsersSuccessfully")
    void shouldListUsersSuccessfully() {
        // Arrange
        when(usuarioRepository.findAll()).thenReturn(List.of(
                usuario(1, "Ana", "ana@mail.com", "ADMIN"),
                usuario(2, "Luis", "luis@mail.com", "CLIENTE")
        ));

        // Act
        List<UsuarioResponse> response = usuarioService.listarUsuarios();

        // Assert
        assertEquals(2, response.size());
        assertEquals("Ana", response.get(0).nombre());
        assertEquals("CLIENTE", response.get(1).rol());
    }

    @Test
    @DisplayName("shouldReturnUserById")
    void shouldReturnUserById() {
        // Arrange
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario(1, "Ana", "ana@mail.com", "ADMIN")));

        // Act
        UsuarioResponse response = usuarioService.obtenerUsuarioPorId(1);

        // Assert
        assertEquals(1, response.id());
        assertEquals("ana@mail.com", response.correo());
    }

    @Test
    @DisplayName("shouldDeleteUserSuccessfully")
    void shouldDeleteUserSuccessfully() {
        // Arrange
        when(usuarioRepository.existsById(1)).thenReturn(true);

        // Act
        usuarioService.eliminarUsuario(1);

        // Assert
        verify(usuarioRepository).deleteById(1);
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenUserIdDoesNotExist")
    void shouldThrowExceptionWhenUserIdDoesNotExist() {
        // Arrange
        when(usuarioRepository.findById(99)).thenReturn(Optional.empty());

        // Act
        RecursoNoEncontradoException exception = assertThrows(
                RecursoNoEncontradoException.class,
                () -> usuarioService.obtenerUsuarioPorId(99)
        );

        // Assert
        assertEquals("Usuario no encontrado", exception.getMessage());
    }

    @Test
    @DisplayName("shouldUpdateUserSuccessfully")
    void shouldUpdateUserSuccessfully() {
        // Arrange
        Usuario usuario = usuario(1, "Ana", "ana@mail.com", "CLIENTE");
        UsuarioUpdateRequest request = new UsuarioUpdateRequest("Ana Silva", "ANA.SILVA@MAIL.COM", "ADMIN");
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findByCorreo("ana.silva@mail.com")).thenReturn(Optional.empty());
        when(usuarioRepository.save(any(Usuario.class))).thenReturn(usuario);

        // Act
        UsuarioResponse response = usuarioService.actualizarUsuario(1, request);

        // Assert
        assertEquals("Ana Silva", response.nombre());
        assertEquals("ana.silva@mail.com", response.correo());
        assertEquals("ADMIN", response.rol());
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenUpdatedEmailAlreadyExists")
    void shouldThrowExceptionWhenUpdatedEmailAlreadyExists() {
        // Arrange
        Usuario usuario = usuario(1, "Ana", "ana@mail.com", "CLIENTE");
        Usuario existente = usuario(2, "Luis", "luis@mail.com", "CLIENTE");
        UsuarioUpdateRequest request = new UsuarioUpdateRequest("Ana", "luis@mail.com", "CLIENTE");
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findByCorreo("luis@mail.com")).thenReturn(Optional.of(existente));

        // Act
        UsuarioYaExisteException exception = assertThrows(
                UsuarioYaExisteException.class,
                () -> usuarioService.actualizarUsuario(1, request)
        );

        // Assert
        assertEquals("Ya existe un usuario con ese correo", exception.getMessage());
    }

    private Usuario usuario(Integer id, String nombre, String correo, String rol) {
        return Usuario.builder()
                .id(id)
                .nombre(nombre)
                .correo(correo)
                .password("hash")
                .rol(rol)
                .build();
    }
}
