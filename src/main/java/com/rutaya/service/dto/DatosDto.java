package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

/**
 * Todo el catálogo de transporte en una sola respuesta, para que el teléfono lo guarde y funcione sin internet.
 * Los paraderos van una sola vez; cada ruta solo dice qué paraderos tiene ([id, minutos_desde_inicio]) y en qué orden.
 */
public record DatosDto(
        String version,
        List<ParaderoItem> paraderos,
        List<RutaItem> rutas
) {

    public record ParaderoItem(Integer id, String nombre, String direccion, double lat, double lng) {
    }

    public record RutaItem(
            Integer id,
            String nombre,
            String tipo,
            String descripcion,
            String color,
            /** NORMAL o LLENA_Y_SALE. */
            String modalidad,
            boolean circular,
            @JsonProperty("minutos_vuelta") Integer minutosVuelta,
            @JsonProperty("frecuencia_min") Integer frecuenciaMin,
            BigDecimal precio,
            @JsonProperty("precio_medio") BigDecimal precioMedio,
            @JsonProperty("hora_inicio") String horaInicio,
            @JsonProperty("hora_fin") String horaFin,
            /** En orden de recorrido: [paradero_id, minutos_desde_inicio (o null)]. */
            List<Integer[]> paraderos,
            /** Trazado: [[lat, lng], ...]. */
            List<double[]> trazado
    ) {
    }
}
