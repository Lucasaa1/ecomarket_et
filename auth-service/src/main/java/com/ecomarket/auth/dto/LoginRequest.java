package com.ecomarket.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo debe tener un formato valido")
        String correo,
        @NotBlank(message = "La password es obligatoria")
        @Size(min = 6, max = 100, message = "La password debe tener entre 6 y 100 caracteres")
        String password
) {
}
