package com.rutaya.service.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.sql.Timestamp;

/**
 * El código trabaja con milisegundos (long), pero en la base de datos se guarda una FECHA legible
 * (por ejemplo 2026-11-09 17:19:00). Esta clase hace la conversión en ambos sentidos.
 */
@Converter
public class MillisAFecha implements AttributeConverter<Long, Timestamp> {

    @Override
    public Timestamp convertToDatabaseColumn(Long ms) {
        return ms == null ? null : new Timestamp(ms);
    }

    @Override
    public Long convertToEntityAttribute(Timestamp fecha) {
        return fecha == null ? null : fecha.getTime();
    }
}
