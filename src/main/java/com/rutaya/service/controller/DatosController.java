package com.rutaya.service.controller;

import com.rutaya.service.dto.ApiResponse;
import com.rutaya.service.dto.DatosDto;
import com.rutaya.service.service.DatosService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Datos de transporte para guardar en el teléfono (modo sin internet). Públicos: no requieren cuenta. */
@RestController
@RequestMapping("/api/datos")
public class DatosController {

    private final DatosService datosService;

    public DatosController(DatosService datosService) {
        this.datosService = datosService;
    }

    /** GET /api/datos/version -> {"version":"20261130..."}: la app compara y descarga solo si cambió. */
    @GetMapping("/version")
    public ApiResponse<Map<String, String>> version() {
        return ApiResponse.ok(Map.of("version", datosService.version()));
    }

    /** GET /api/datos -> rutas, paraderos, trazados, empresas y lugares populares en un solo paquete. */
    @GetMapping
    public ApiResponse<DatosDto> datos() {
        return ApiResponse.ok(datosService.datos());
    }
}
