package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.rutaya.service.entity.Viaje;
import com.rutaya.service.service.Fechas;

import java.math.BigDecimal;

/** Un viaje del historial tal como se devuelve a la app. */
public record ViajeDto(
        String id,
        @JsonProperty("ruta_id") Integer rutaId,
        @JsonProperty("ruta_nombre") String rutaNombre,
        @JsonProperty("tipo_transporte") String tipoTransporte,
        String origen,
        String destino,
        @JsonProperty("paradero_subida") String paraderoSubida,
        @JsonProperty("paradero_bajada") String paraderoBajada,
        BigDecimal costo,
        Integer minutos,
        String inicio,
        String fin,
        String estado,
        long creado
) {

    public static ViajeDto de(Viaje v) {
        return new ViajeDto(v.getId(), v.getRutaId(), v.getRutaNombre(), v.getTipoTransporte(), v.getOrigen(),
                v.getDestino(), v.getParaderoSubida(), v.getParaderoBajada(), v.getCosto(), v.getMinutos(),
                Fechas.aTexto(v.getInicio()), Fechas.aTexto(v.getFin()), v.getEstado(), v.getCreado());
    }
}
