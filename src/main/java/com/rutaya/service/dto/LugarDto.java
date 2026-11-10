package com.rutaya.service.dto;

import com.rutaya.service.entity.Lugar;

public record LugarDto(String id, String tipo, String nombre, String direccion, double latitud, double longitud,
                       long creado) {

    public static LugarDto de(Lugar l) {
        return new LugarDto(l.getId(), l.getTipo(), l.getNombre(), l.getDireccion(), l.getLatitud(),
                l.getLongitud(), l.getCreado());
    }
}
