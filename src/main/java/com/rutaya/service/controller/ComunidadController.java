package com.rutaya.service.controller;

import com.rutaya.service.dto.ApiResponse;
import com.rutaya.service.dto.ComunidadDto;
import com.rutaya.service.dto.NotaRequest;
import com.rutaya.service.dto.ReporteRequest;
import com.rutaya.service.security.AuthInterceptor;
import com.rutaya.service.service.ComunidadService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Parte comunitaria. Lo público (promedios, reportes vigentes, uso) está en /api/comunidad/**;
 * lo que requiere cuenta (calificar, reportar, confirmar) está en /api/me/**.
 */
@RestController
@RequestMapping("/api")
public class ComunidadController {

    private final ComunidadService servicio;

    public ComunidadController(ComunidadService servicio) {
        this.servicio = servicio;
    }

    // ---- públicos

    @GetMapping("/comunidad/notas")
    public ApiResponse<List<ComunidadDto.RutaNota>> notas() {
        return ApiResponse.ok(servicio.notas());
    }

    @GetMapping("/comunidad/notas/{rutaId}")
    public ApiResponse<ComunidadDto.DetalleNota> detalle(@PathVariable Integer rutaId) {
        return ApiResponse.ok(servicio.detalle(rutaId));
    }

    @GetMapping("/comunidad/reportes")
    public ApiResponse<List<ComunidadDto.ReporteItem>> reportes() {
        return ApiResponse.ok(servicio.reportesVigentes(null));
    }

    @GetMapping("/comunidad/uso")
    public ApiResponse<List<ComunidadDto.UsoRuta>> uso() {
        return ApiResponse.ok(servicio.usoGeneral());
    }

    // ---- con cuenta

    @GetMapping("/me/calificaciones")
    public ApiResponse<List<ComunidadDto.MiNota>> misNotas(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId) {
        return ApiResponse.ok(servicio.misNotas(usuarioId));
    }

    @PutMapping("/me/calificaciones/{rutaId}")
    public ApiResponse<ComunidadDto.MiNota> calificar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                                       @PathVariable Integer rutaId,
                                                       @Valid @RequestBody NotaRequest request) {
        return ApiResponse.ok(servicio.calificar(usuarioId, rutaId, request));
    }

    @DeleteMapping("/me/calificaciones/{rutaId}")
    public ApiResponse<Map<String, Integer>> quitarNota(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                                         @PathVariable Integer rutaId) {
        servicio.quitarNota(usuarioId, rutaId);
        return ApiResponse.ok(Map.of("ruta_id", rutaId));
    }

    @GetMapping("/me/reportes")
    public ApiResponse<List<ComunidadDto.ReporteItem>> misReportes(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId) {
        return ApiResponse.ok(servicio.reportesVigentes(usuarioId));
    }

    @PostMapping("/me/reportes")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Map<String, Boolean>> reportar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                                       @Valid @RequestBody ReporteRequest request) {
        servicio.reportar(usuarioId, request);
        return ApiResponse.ok(Map.of("creado", true));
    }

    @PostMapping("/me/reportes/{id}/confirmar")
    public ApiResponse<Map<String, String>> confirmar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                                       @PathVariable String id) {
        servicio.confirmar(usuarioId, id);
        return ApiResponse.ok(Map.of("id", id));
    }

    @DeleteMapping("/me/reportes/{id}")
    public ApiResponse<Map<String, String>> borrarReporte(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                                           @PathVariable String id) {
        servicio.borrarReporte(usuarioId, id);
        return ApiResponse.ok(Map.of("id", id));
    }
}
