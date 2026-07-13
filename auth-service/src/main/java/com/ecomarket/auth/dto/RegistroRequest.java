package com.ecomarket.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para registrar un usuario")
public record RegistroRequest(
        @Schema(description = "Nombre del usuario", example = "Cliente Eco", minLength = 2, maxLength = 100, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres")
        String nombre,
        @Schema(description = "Correo electronico unico", example = "cliente@ecomarket.cl", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo debe tener un formato valido")
        String correo,
        @Schema(description = "Password del usuario", example = "cliente123", minLength = 6, maxLength = 100, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "La password es obligatoria")
        @Size(min = 6, max = 100, message = "La password debe tener entre 6 y 100 caracteres")
        String password,
        @Schema(description = "Rol del usuario", example = "CLIENTE", allowableValues = {"ADMIN", "CLIENTE"}, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "El rol es obligatorio")
        @Size(min = 5, max = 7, message = "El rol debe ser ADMIN o CLIENTE")
        @Pattern(regexp = "ADMIN|CLIENTE", message = "El rol debe ser ADMIN o CLIENTE")
        String rol
) {
}
