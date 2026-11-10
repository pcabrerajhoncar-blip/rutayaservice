package com.rutaya.service.controller;

import com.rutaya.service.dto.ApiResponse;
import com.rutaya.service.dto.RutaTrazadoDto;
import com.rutaya.service.service.RutaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rutas")
public class RutaController {

    private final RutaService rutaService;

    public RutaController(RutaService rutaService) {
        this.rutaService = rutaService;
    }

    /** GET /api/rutas/trazados -> todas las rutas con paraderos y trazado. */
    @GetMapping("/trazados")
    public ApiResponse<List<RutaTrazadoDto>> trazados() {
        return ApiResponse.ok(rutaService.trazados());
    }

    /**
     * GET /api/rutas/cercanas?origen_lat=&origen_lng=&destino_lat=&destino_lng=&radio=1000
     * -> solo las rutas con un paradero a menos de "radio" metros del origen y otro del destino.
     */
    @GetMapping("/cercanas")
    public ApiResponse<List<RutaTrazadoDto>> cercanas(@RequestParam("origen_lat") double origenLat,
                                                       @RequestParam("origen_lng") double origenLng,
                                                       @RequestParam("destino_lat") double destinoLat,
                                                       @RequestParam("destino_lng") double destinoLng,
                                                       @RequestParam(defaultValue = "1000") double radio) {
        return ApiResponse.ok(rutaService.cercanas(origenLat, origenLng, destinoLat, destinoLng, radio));
    }
}
