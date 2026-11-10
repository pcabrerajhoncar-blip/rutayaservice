package com.rutaya.service.dto;

import com.rutaya.service.entity.Contacto;

public record ContactoDto(String id, String nombre, String telefono, long creado) {

    public static ContactoDto de(Contacto c) {
        return new ContactoDto(c.getId(), c.getNombre(), c.getTelefono(), c.getCreado());
    }
}
