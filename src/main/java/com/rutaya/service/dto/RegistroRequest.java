package com.rutaya.service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos para crear una cuenta (solo correo y contraseña). */
public record RegistroRequest(
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 80, message = "El nombre es demasiado largo.") String nombre,
        @NotBlank(message = "El correo es obligatorio.")
        @Size(max = 120, message = "El correo es demasiado largo.") String correo,
        @NotBlank(message = "La contraseña es obligatoria.")
        @Size(min = 6, max = 72, message = "La contraseña debe tener entre 6 y 72 caracteres.") String clave
) {
}
