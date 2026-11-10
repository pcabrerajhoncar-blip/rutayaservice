package com.rutaya.service.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/** Nueva ubicación del viajero (cada pocos segundos) y, opcionalmente, aviso de emergencia. */
public record UbicacionRequest(
        @NotNull(message = "La latitud es obligatoria.")
        @DecimalMin(value = "-90", message = "Latitud inválida.")
        @DecimalMax(value = "90", message = "Latitud inválida.") Double lat,
        @NotNull(message = "La longitud es obligatoria.")
        @DecimalMin(value = "-180", message = "Longitud inválida.")
        @DecimalMax(value = "180", message = "Longitud inválida.") Double lng,
        Boolean sos
) {
}
