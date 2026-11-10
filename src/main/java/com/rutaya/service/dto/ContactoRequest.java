package com.rutaya.service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ContactoRequest(
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 80, message = "El nombre es demasiado largo.") String nombre,
        @NotBlank(message = "El teléfono es obligatorio.")
        @Size(max = 20, message = "El teléfono es demasiado largo.") String telefono
) {
}
