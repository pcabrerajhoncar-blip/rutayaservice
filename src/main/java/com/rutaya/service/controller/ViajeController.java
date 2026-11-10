package com.rutaya.service.controller;

import com.rutaya.service.dto.ApiResponse;
import com.rutaya.service.dto.ResumenDto;
import com.rutaya.service.dto.ViajeDto;
import com.rutaya.service.dto.ViajeRequest;
import com.rutaya.service.security.AuthInterceptor;
import com.rutaya.service.service.ViajeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Historial en la nube de la cuenta (requiere sesión). */
@RestController
@RequestMapping("/api/viajes")
public class ViajeController {

    private final ViajeService viajeService;

    public ViajeController(ViajeService viajeService) {
        this.viajeService = viajeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ViajeDto> guardar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                          @Valid @RequestBody ViajeRequest request) {
        return ApiResponse.ok(viajeService.guardar(usuarioId, request));
    }

    /** GET /api/viajes?offset=0&limit=20 -> historial paginado (más reciente primero). */
    @GetMapping
    public ApiResponse<List<ViajeDto>> listar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                               @RequestParam(defaultValue = "0") int offset,
                                               @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(viajeService.listar(usuarioId, offset, limit));
    }

    /** GET /api/viajes/resumen -> estadísticas personales. */
    @GetMapping("/resumen")
    public ApiResponse<ResumenDto> resumen(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId) {
        return ApiResponse.ok(viajeService.resumen(usuarioId));
    }

    @GetMapping("/{id}")
    public ApiResponse<ViajeDto> obtener(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                          @PathVariable String id) {
        return ApiResponse.ok(viajeService.obtener(usuarioId, id));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Map<String, String>> eliminar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                                      @PathVariable String id) {
        viajeService.eliminar(usuarioId, id);
        return ApiResponse.ok(Map.of("id", id));
    }

    /** DELETE /api/viajes -> borra todo el historial de la cuenta. */
    @DeleteMapping
    public ApiResponse<Map<String, Boolean>> eliminarTodos(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId) {
        viajeService.eliminarTodos(usuarioId);
        return ApiResponse.ok(Map.of("borrado", true));
    }
}
