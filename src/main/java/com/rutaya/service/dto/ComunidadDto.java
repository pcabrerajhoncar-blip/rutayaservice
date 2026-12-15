package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** Respuestas de calificaciones, reportes y uso de rutas (la parte "comunitaria" de la app). */
public final class ComunidadDto {

    private ComunidadDto() {
    }

    /** Promedio de estrellas de una ruta. */
    public record RutaNota(@JsonProperty("ruta_id") Integer rutaId, double promedio, long total) {
    }

    public record Comentario(String nombre, int estrellas, String comentario, long fecha) {
    }

    /** Promedio, cantidad, cuántas personas dieron 1..5 estrellas y los últimos comentarios. */
    public record DetalleNota(double promedio, long total, int[] distribucion, List<Comentario> comentarios) {
    }

    /** La calificación que dio la persona que consulta. */
    public record MiNota(@JsonProperty("ruta_id") Integer rutaId, int estrellas, String comentario) {
    }

    public record ReporteItem(
            String id,
            @JsonProperty("ruta_id") Integer rutaId,
            String tipo,
            String descripcion,
            Double lat,
            Double lng,
            long creado,
            long vence,
            long confirmaciones,
            /** La persona que consulta ya lo confirmó. */
            boolean confirmado,
            /** El reporte es de la persona que consulta. */
            boolean mio
    ) {
    }

    /** Cantidad de viajes en una ruta. */
    public record UsoRuta(String nombre, long viajes) {
    }
}
