package com.rutaya.service.controller;

import com.rutaya.service.dto.ApiResponse;
import com.rutaya.service.dto.LugarDto;
import com.rutaya.service.dto.LugarRequest;
import com.rutaya.service.security.AuthInterceptor;
import com.rutaya.service.service.LugarService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/lugares")
public class LugarController {

    private final LugarService lugarService;

    public LugarController(LugarService lugarService) {
        this.lugarService = lugarService;
    }

    @GetMapping
    public ApiResponse<List<LugarDto>> listar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId) {
        return ApiResponse.ok(lugarService.listar(usuarioId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<LugarDto> guardar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                          @Valid @RequestBody LugarRequest request) {
        return ApiResponse.ok(lugarService.guardar(usuarioId, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Map<String, String>> eliminar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                                      @PathVariable String id) {
        lugarService.eliminar(usuarioId, id);
        return ApiResponse.ok(Map.of("id", id));
    }
}
