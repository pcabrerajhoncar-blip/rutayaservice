package com.rutaya.service.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LugarRequest(
        @NotBlank(message = "El tipo es obligatorio.")
        @Pattern(regexp = "casa|trabajo|otro", message = "El tipo debe ser casa, trabajo u otro.") String tipo,
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 80, message = "El nombre es demasiado largo.") String nombre,
        @Size(max = 200, message = "La dirección es demasiado larga.") String direccion,
        @NotNull(message = "La latitud es obligatoria.")
        @DecimalMin(value = "-90", message = "Latitud inválida.")
        @DecimalMax(value = "90", message = "Latitud inválida.") Double latitud,
        @NotNull(message = "La longitud es obligatoria.")
        @DecimalMin(value = "-180", message = "Longitud inválida.")
        @DecimalMax(value = "180", message = "Longitud inválida.") Double longitud
) {
}
