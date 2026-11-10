package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Respuesta al empezar a compartir: el token y la ruta relativa de la página de seguimiento. */
public record CompartirDto(String token, @JsonProperty("enlace_ruta") String enlaceRuta) {
}
