package com.rutaya.service.exception;

/** No existe lo que se pidió (responde 404). */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
