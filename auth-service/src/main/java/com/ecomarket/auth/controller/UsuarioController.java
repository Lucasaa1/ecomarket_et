package com.ecomarket.auth.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.ecomarket.auth.dto.UsuarioUpdateRequest;
import com.ecomarket.auth.dto.UsuarioResponse;
import com.ecomarket.auth.service.UsuarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/v1/usuarios")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
@Tag(name = "Usuarios", description = "Operaciones de consulta y eliminacion de usuarios")
@SecurityRequirement(name = "bearerAuth")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @Operation(summary = "Listar usuarios", description = "Obtiene todos los usuarios registrados.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuarios encontrados"),
            @ApiResponse(responseCode = "204", description = "No existen usuarios registrados"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado")
    })
    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listarUsuarios() {
        log.info("HTTP GET /api/v1/usuarios iniciado");
        List<UsuarioResponse> usuarios = usuarioService.listarUsuarios();
        log.info("HTTP GET /api/v1/usuarios finalizado. Total={}", usuarios.size());
        if (usuarios.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(usuarios);
    }

    @Operation(summary = "Obtener usuario", description = "Obtiene un usuario por su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario encontrado"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Usuario no encontrado")
    })
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> obtenerUsuario(@PathVariable @Positive(message = "El id debe ser mayor que 0") Integer id) {
        log.info("HTTP GET /api/v1/usuarios/{} iniciado", id);
        UsuarioResponse usuario = usuarioService.obtenerUsuarioPorId(id);
        log.info("HTTP GET /api/v1/usuarios/{} finalizado", id);
        return ResponseEntity.ok(usuario);
    }

    @Operation(summary = "Eliminar usuario", description = "Elimina un usuario por su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Usuario eliminado correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Usuario no encontrado")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarUsuario(@PathVariable @Positive(message = "El id debe ser mayor que 0") Integer id) {
        log.info("HTTP DELETE /api/v1/usuarios/{} iniciado", id);
        usuarioService.eliminarUsuario(id);
        log.info("HTTP DELETE /api/v1/usuarios/{} finalizado", id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Actualizar usuario", description = "Actualiza nombre, correo y rol de un usuario existente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario actualizado correctamente"),
            @ApiResponse(responseCode = "400", description = "Solicitud invalida"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Usuario no encontrado"),
            @ApiResponse(responseCode = "409", description = "Correo ya registrado")
    })
    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponse> actualizarUsuario(
            @PathVariable @Positive(message = "El id debe ser mayor que 0") Integer id,
            @Valid @RequestBody UsuarioUpdateRequest request
    ) {
        log.info("HTTP PUT /api/v1/usuarios/{} iniciado", id);
        UsuarioResponse usuario = usuarioService.actualizarUsuario(id, request);
        log.info("HTTP PUT /api/v1/usuarios/{} finalizado", id);
        return ResponseEntity.ok(usuario);
    }
}
