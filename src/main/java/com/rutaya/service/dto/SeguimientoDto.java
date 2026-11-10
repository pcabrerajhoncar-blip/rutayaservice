package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.rutaya.service.entity.Comparticion;

/** Lo que ve la persona de confianza en el enlace (sin datos privados como correo). */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record SeguimientoDto(
        String nombre,
        @JsonProperty("ruta_nombre") String rutaNombre,
        String destino,
        Double lat,
        Double lng,
        long actualizado,
        boolean activo,
        boolean sos
) {

    public static SeguimientoDto de(Comparticion c) {
        return new SeguimientoDto(c.getNombre(), c.getRutaNombre(), c.getDestino(), c.getLatitud(),
                c.getLongitud(), c.getActualizado(), c.isActivo(), c.isSos());
    }
}
