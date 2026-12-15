package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReporteRequest(
        @JsonProperty("ruta_id") Integer rutaId,
        @NotBlank(message = "Elige qué quieres reportar.") String tipo,
        @Size(max = 300, message = "La descripción es demasiado larga (máximo 300 letras).") String descripcion,
        Double lat,
        Double lng
) {
}
