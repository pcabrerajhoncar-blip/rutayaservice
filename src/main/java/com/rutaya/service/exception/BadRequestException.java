package com.rutaya.service.exception;

/** Datos inválidos enviados por la app (responde 400). */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
