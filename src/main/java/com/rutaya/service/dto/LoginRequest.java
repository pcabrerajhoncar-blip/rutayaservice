package com.rutaya.service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "El correo es obligatorio.")
        @Size(max = 120, message = "El correo es demasiado largo.") String correo,
        @NotBlank(message = "La contraseña es obligatoria.")
        @Size(max = 72, message = "La contraseña es demasiado larga.") String clave
) {
}
