package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

/** Estadísticas personales (viajes finalizados) y las rutas que más usa la persona. */
public record ResumenDto(
        long viajes,
        long minutos,
        BigDecimal gasto,
        @JsonProperty("mas_usadas") List<ComunidadDto.UsoRuta> masUsadas
) {
}
