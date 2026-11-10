package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambiarClaveRequest(
        @NotBlank(message = "Escribe tu contraseña actual.")
        @JsonProperty("clave_actual") String claveActual,
        @NotBlank(message = "Escribe la nueva contraseña.")
        @Size(min = 6, max = 72, message = "La nueva contraseña debe tener entre 6 y 72 caracteres.")
        @JsonProperty("clave_nueva") String claveNueva
) {
}
