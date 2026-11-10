package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Datos que la app envía para guardar un viaje terminado. */
public record ViajeRequest(
        /** Opcional: UUID generado por la app. Si se repite, el viaje se actualiza (no se duplica). */
        String id,
        @JsonProperty("ruta_id") Integer rutaId,
        @NotBlank(message = "El nombre de la ruta es obligatorio.")
        @Size(max = 120, message = "El nombre de la ruta es demasiado largo.")
        @JsonProperty("ruta_nombre") String rutaNombre,
        @Size(max = 40, message = "El tipo de transporte es demasiado largo.")
        @JsonProperty("tipo_transporte") String tipoTransporte,
        @Size(max = 200, message = "El origen es demasiado largo.") String origen,
        @Size(max = 200, message = "El destino es demasiado largo.") String destino,
        @Size(max = 120, message = "El paradero de subida es demasiado largo.")
        @JsonProperty("paradero_subida") String paraderoSubida,
        @Size(max = 120, message = "El paradero de bajada es demasiado largo.")
        @JsonProperty("paradero_bajada") String paraderoBajada,
        @DecimalMin(value = "0", message = "El costo no puede ser negativo.") BigDecimal costo,
        @Min(value = 0, message = "Los minutos no pueden ser negativos.") Integer minutos,
        @Size(max = 30, message = "La hora de inicio es demasiado larga.") String inicio,
        @Size(max = 30, message = "La hora de fin es demasiado larga.") String fin,
        @NotBlank(message = "El estado es obligatorio.")
        @Pattern(regexp = "Finalizado|Cancelado", message = "El estado debe ser Finalizado o Cancelado.")
        String estado
) {
}
