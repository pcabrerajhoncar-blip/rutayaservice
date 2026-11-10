package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

/** Una ruta con sus paraderos y su trazado ([[lat,lng], ...]); lo que consume la app para planificar viajes. */
public record RutaTrazadoDto(
        Integer id,
        String nombre,
        @JsonProperty("tipo_transporte") String tipoTransporte,
        String descripcion,
        @JsonProperty("es_circular") boolean esCircular,
        @JsonProperty("minutos_vuelta") Integer minutosVuelta,
        @JsonProperty("frecuencia_min") Integer frecuenciaMin,
        BigDecimal precio,
        List<ParaderoDto> paraderos,
        List<double[]> trazado
) {
}
