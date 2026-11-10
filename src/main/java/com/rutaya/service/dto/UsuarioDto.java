package com.rutaya.service.dto;

import com.rutaya.service.entity.Usuario;

public record UsuarioDto(String id, String correo, String nombre, long creado) {

    public static UsuarioDto de(Usuario u) {
        return new UsuarioDto(u.getId(), u.getCorreo(), u.getNombre(), u.getCreado());
    }
}
