package com.rutaya.service.controller;

import com.rutaya.service.dto.ApiResponse;
import com.rutaya.service.dto.CompartirDto;
import com.rutaya.service.dto.CompartirRequest;
import com.rutaya.service.dto.SeguimientoDto;
import com.rutaya.service.dto.UbicacionRequest;
import com.rutaya.service.security.AuthInterceptor;
import com.rutaya.service.service.CompartirService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Compartir la ubicación del viaje con personas de confianza mediante un enlace. */
@RestController
public class CompartirController {

    private final CompartirService compartirService;

    public CompartirController(CompartirService compartirService) {
        this.compartirService = compartirService;
    }

    /** POST /api/compartir -> empieza a compartir (requiere sesión). Devuelve el token del enlace. */
    @PostMapping("/api/compartir")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CompartirDto> iniciar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                              @Valid @RequestBody CompartirRequest request) {
        return ApiResponse.ok(compartirService.iniciar(usuarioId, request));
    }

    /** PUT /api/compartir/{token}/ubicacion -> la app envía su posición cada pocos segundos. */
    @PutMapping("/api/compartir/{token}/ubicacion")
    public ApiResponse<Map<String, Boolean>> actualizar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                                         @PathVariable String token,
                                                         @Valid @RequestBody UbicacionRequest request) {
        compartirService.actualizar(usuarioId, token, request);
        return ApiResponse.ok(Map.of("ok", true));
    }

    /** DELETE /api/compartir/{token} -> deja de compartir y borra la ubicación guardada. */
    @DeleteMapping("/api/compartir/{token}")
    public ApiResponse<Map<String, Boolean>> terminar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                                       @PathVariable String token) {
        compartirService.terminar(usuarioId, token);
        return ApiResponse.ok(Map.of("terminado", true));
    }

    /** GET /api/seguimiento/{token} -> público: lo que ve la persona de confianza. */
    @GetMapping("/api/seguimiento/{token}")
    public ApiResponse<SeguimientoDto> ver(@PathVariable String token) {
        return ApiResponse.ok(compartirService.ver(token));
    }
}
