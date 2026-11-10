package com.rutaya.service.exception;

/** El dato choca con uno existente (responde 409). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
