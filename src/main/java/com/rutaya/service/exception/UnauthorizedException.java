package com.rutaya.service.exception;

/** Falta iniciar sesión o el token no es válido (HTTP 401). */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
