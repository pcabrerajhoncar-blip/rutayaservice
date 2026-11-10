package com.rutaya.service.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Para comprobar en el navegador que la API está viva (también lo usa Render). */
@RestController
public class SaludController {

    @GetMapping("/")
    public Map<String, Object> raiz() {
        return Map.of("success", true, "servicio", "rutayaservice", "estado", "en línea");
    }
}
