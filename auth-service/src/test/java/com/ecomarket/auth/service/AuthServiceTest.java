package com.ecomarket.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecomarket.auth.dto.LoginRequest;
import com.ecomarket.auth.dto.LoginResponse;
import com.ecomarket.auth.dto.RegistroRequest;
import com.ecomarket.auth.dto.UsuarioResponse;
import com.ecomarket.auth.exception.CredencialesInvalidasException;
import com.ecomarket.auth.exception.UsuarioYaExisteException;
import com.ecomarket.auth.model.Usuario;
import com.ecomarket.auth.repository.UsuarioRepository;
import com.ecomarket.auth.security.JwtService;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private UsuarioService usuarioService;

    @Mock
    private JwtService jwtService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("shouldRegisterUserSuccessfully")
    void shouldRegisterUserSuccessfully() {
        // Arrange
        RegistroRequest request = new RegistroRequest("  Ana Lopez  ", "ANA@MAIL.COM ", "secret123", " cliente ");
        Usuario guardado = usuario(1, "Ana Lopez", "ana@mail.com", "hash", "CLIENTE");
        UsuarioResponse esperado = new UsuarioResponse(1, "Ana Lopez", "ana@mail.com", "CLIENTE");

        when(usuarioRepository.findByCorreo("ana@mail.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secret123")).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class))).thenReturn(guardado);
        when(usuarioService.mapearUsuarioResponse(guardado)).thenReturn(esperado);

        // Act
        UsuarioResponse response = authService.registrar(request);

        // Assert
        assertEquals(esperado, response);
        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(usuarioCaptor.capture());
        assertEquals("Ana Lopez", usuarioCaptor.getValue().getNombre());
        assertEquals("ana@mail.com", usuarioCaptor.getValue().getCorreo());
        assertEquals("CLIENTE", usuarioCaptor.getValue().getRol());
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenEmailAlreadyExists")
    void shouldThrowExceptionWhenEmailAlreadyExists() {
        // Arrange
        RegistroRequest request = new RegistroRequest("Ana", "ana@mail.com", "secret123", "CLIENTE");
        when(usuarioRepository.findByCorreo("ana@mail.com"))
                .thenReturn(Optional.of(usuario(1, "Ana", "ana@mail.com", "hash", "CLIENTE")));

        // Act
        UsuarioYaExisteException exception = assertThrows(
                UsuarioYaExisteException.class,
                () -> authService.registrar(request)
        );

        // Assert
        assertEquals("Ya existe un usuario con ese correo", exception.getMessage());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("shouldLoginSuccessfully")
    void shouldLoginSuccessfully() {
        // Arrange
        LoginRequest request = new LoginRequest(" ANA@MAIL.COM ", "secret123");
        Usuario usuario = usuario(1, "Ana", "ana@mail.com", "hash", "ADMIN");
        UsuarioResponse usuarioResponse = new UsuarioResponse(1, "Ana", "ana@mail.com", "ADMIN");

        when(usuarioRepository.findByCorreo("ana@mail.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("secret123", "hash")).thenReturn(true);
        when(jwtService.generarToken(usuario)).thenReturn("jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(3600000);
        when(usuarioService.mapearUsuarioResponse(usuario)).thenReturn(usuarioResponse);

        // Act
        LoginResponse response = authService.login(request);

        // Assert
        assertEquals("jwt-token", response.token());
        assertEquals("Bearer", response.tipo());
        assertEquals(3600000, response.expiraEn());
        assertEquals(usuarioResponse, response.usuario());
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenPasswordIsIncorrect")
    void shouldThrowExceptionWhenPasswordIsIncorrect() {
        // Arrange
        LoginRequest request = new LoginRequest("ana@mail.com", "badpass");
        Usuario usuario = usuario(1, "Ana", "ana@mail.com", "hash", "ADMIN");

        when(usuarioRepository.findByCorreo("ana@mail.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("badpass", "hash")).thenReturn(false);

        // Act
        CredencialesInvalidasException exception = assertThrows(
                CredencialesInvalidasException.class,
                () -> authService.login(request)
        );

        // Assert
        assertEquals("Credenciales invalidas", exception.getMessage());
        verify(jwtService, never()).generarToken(any(Usuario.class));
    }

    @Test
    @DisplayName("shouldThrowExceptionWhenUserDoesNotExist")
    void shouldThrowExceptionWhenUserDoesNotExist() {
        // Arrange
        LoginRequest request = new LoginRequest("desconocido@mail.com", "secret123");
        when(usuarioRepository.findByCorreo("desconocido@mail.com")).thenReturn(Optional.empty());

        // Act
        CredencialesInvalidasException exception = assertThrows(
                CredencialesInvalidasException.class,
                () -> authService.login(request)
        );

        // Assert
        assertTrue(exception.getMessage().contains("Credenciales invalidas"));
        verify(passwordEncoder, never()).matches(any(CharSequence.class), any(String.class));
    }

    private Usuario usuario(Integer id, String nombre, String correo, String password, String rol) {
        return Usuario.builder()
                .id(id)
                .nombre(nombre)
                .correo(correo)
                .password(password)
                .rol(rol)
                .build();
    }
}
