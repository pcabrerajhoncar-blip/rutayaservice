package com.rutaya.service.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** Conversión entre el texto de fecha de la app y los milisegundos que se guardan como fecha en la base. */
public final class Fechas {

    public static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final DateTimeFormatter APP = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter[] ACEPTADOS = {
            APP,
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ISO_LOCAL_DATE_TIME
    };

    private Fechas() {
    }

    /** Texto → milisegundos. Devuelve null si está vacío o no se entiende. */
    public static Long aMillis(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        for (DateTimeFormatter f : ACEPTADOS) {
            try {
                return LocalDateTime.parse(texto.trim(), f).atZone(LIMA).toInstant().toEpochMilli();
            } catch (DateTimeParseException ignorado) {
                // prueba el siguiente formato
            }
        }
        return null;
    }

    /** Milisegundos → "09/11/2026 17:19" (hora de Perú). */
    public static String aTexto(Long ms) {
        return ms == null ? null : APP.format(java.time.Instant.ofEpochMilli(ms).atZone(LIMA));
    }
}
