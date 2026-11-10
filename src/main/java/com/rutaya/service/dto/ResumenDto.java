package com.rutaya.service.dto;

import java.math.BigDecimal;

/** Estadísticas personales (viajes finalizados). */
public record ResumenDto(long viajes, long minutos, BigDecimal gasto) {
}
