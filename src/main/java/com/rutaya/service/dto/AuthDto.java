package com.rutaya.service.dto;

/** Respuesta de registro/login: el token que la app guarda y envía en cada petición. */
public record AuthDto(String token, UsuarioDto usuario) {
}
