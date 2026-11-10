package com.rutaya.service.service;

import com.rutaya.service.exception.BadRequestException;

import java.util.UUID;

/** Validaciones pequeñas que comparten los servicios. */
final class Validar {

    private Validar() {
    }

    /** Devuelve el UUID recibido, o uno nuevo si no se envió ninguno. */
    static String uuidOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return UUID.randomUUID().toString();
        }
        try {
            return UUID.fromString(valor.trim()).toString();
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("El id debe ser un UUID válido.");
        }
    }
}
