package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Un paradero dentro de una ruta (mismo formato JSON que usaba la API en PHP). */
public record ParaderoDto(
        Integer id,
        String nombre,
        String direccion,
        double latitud,
        double longitud,
        Integer orden,
        @JsonProperty("minutos_desde_inicio") Integer minutosDesdeInicio
) {
}
