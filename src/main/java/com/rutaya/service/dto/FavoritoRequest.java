package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Datos que la app envía para guardar una ruta favorita. */
public record FavoritoRequest(
        @NotNull(message = "La ruta es obligatoria.")
        @JsonProperty("ruta_id") Integer rutaId,
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 120, message = "El nombre es demasiado largo.") String nombre,
        @Size(max = 200, message = "El texto del origen es demasiado largo.")
        @JsonProperty("origen_texto") String origenTexto,
        @Size(max = 200, message = "El texto del destino es demasiado largo.")
        @JsonProperty("destino_texto") String destinoTexto,
        @NotNull(message = "La latitud del origen es obligatoria.")
        @DecimalMin(value = "-90", message = "Latitud de origen inválida.")
        @DecimalMax(value = "90", message = "Latitud de origen inválida.")
        @JsonProperty("origen_lat") Double origenLat,
        @NotNull(message = "La longitud del origen es obligatoria.")
        @DecimalMin(value = "-180", message = "Longitud de origen inválida.")
        @DecimalMax(value = "180", message = "Longitud de origen inválida.")
        @JsonProperty("origen_lng") Double origenLng,
        @NotNull(message = "La latitud del destino es obligatoria.")
        @DecimalMin(value = "-90", message = "Latitud de destino inválida.")
        @DecimalMax(value = "90", message = "Latitud de destino inválida.")
        @JsonProperty("destino_lat") Double destinoLat,
        @NotNull(message = "La longitud del destino es obligatoria.")
        @DecimalMin(value = "-180", message = "Longitud de destino inválida.")
        @DecimalMax(value = "180", message = "Longitud de destino inválida.")
        @JsonProperty("destino_lng") Double destinoLng
) {
}
