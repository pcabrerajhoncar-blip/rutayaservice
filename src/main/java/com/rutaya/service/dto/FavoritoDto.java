package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.rutaya.service.entity.Favorito;

/** Una ruta favorita tal como se devuelve a la app. */
public record FavoritoDto(
        String id,
        @JsonProperty("ruta_id") Integer rutaId,
        String nombre,
        @JsonProperty("origen_texto") String origenTexto,
        @JsonProperty("destino_texto") String destinoTexto,
        @JsonProperty("origen_lat") double origenLat,
        @JsonProperty("origen_lng") double origenLng,
        @JsonProperty("destino_lat") double destinoLat,
        @JsonProperty("destino_lng") double destinoLng,
        long creado
) {

    public static FavoritoDto de(Favorito f) {
        return new FavoritoDto(f.getId(), f.getRutaId(), f.getNombre(), f.getOrigenTexto(), f.getDestinoTexto(),
                f.getOrigenLat(), f.getOrigenLng(), f.getDestinoLat(), f.getDestinoLng(), f.getCreado());
    }
}
