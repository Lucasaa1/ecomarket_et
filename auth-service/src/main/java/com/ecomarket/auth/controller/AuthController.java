package com.ecomarket.auth.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecomarket.auth.dto.LoginRequest;
import com.ecomarket.auth.dto.LoginResponse;
import com.ecomarket.auth.dto.RegistroRequest;
import com.ecomarket.auth.dto.UsuarioResponse;
import com.ecomarket.auth.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
@Tag(name = "Autenticacion", description = "Operaciones de registro e inicio de sesion")
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Registrar usuario", description = "Crea una nueva cuenta de usuario en EcoMarket.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario registrado correctamente"),
            @ApiResponse(responseCode = "400", description = "Solicitud invalida"),
            @ApiResponse(responseCode = "409", description = "Usuario ya existe")
    })
    @PostMapping("/register")
    public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody RegistroRequest request) {
        log.info("HTTP POST /api/v1/auth/register iniciado para correo {}", request.correo());
        UsuarioResponse response = authService.registrar(request);
        log.info("HTTP POST /api/v1/auth/register finalizado con usuario id {}", response.id());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Iniciar sesion", description = "Autentica al usuario y retorna un token JWT.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login exitoso"),
            @ApiResponse(responseCode = "400", description = "Solicitud invalida"),
            @ApiResponse(responseCode = "401", description = "Credenciales invalidas")
    })
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        log.info("HTTP POST /api/v1/auth/login iniciado para correo {}", request.correo());
        LoginResponse response = authService.login(request);
        log.info("HTTP POST /api/v1/auth/login finalizado para usuario id {}", response.usuario().id());
        return ResponseEntity.ok(response);
    }
}
