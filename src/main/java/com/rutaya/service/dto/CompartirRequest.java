package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Inicio de un viaje compartido. */
public record CompartirRequest(
        @Size(max = 120, message = "El nombre de la ruta es demasiado largo.")
        @JsonProperty("ruta_nombre") String rutaNombre,
        @Size(max = 200, message = "El destino es demasiado largo.") String destino,
        @NotNull(message = "La latitud es obligatoria.")
        @DecimalMin(value = "-90", message = "Latitud inválida.")
        @DecimalMax(value = "90", message = "Latitud inválida.") Double lat,
        @NotNull(message = "La longitud es obligatoria.")
        @DecimalMin(value = "-180", message = "Longitud inválida.")
        @DecimalMax(value = "180", message = "Longitud inválida.") Double lng
) {
}
