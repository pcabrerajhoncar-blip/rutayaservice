package com.rutaya.service.controller;

import com.rutaya.service.dto.ApiResponse;
import com.rutaya.service.dto.FavoritoDto;
import com.rutaya.service.dto.FavoritoRequest;
import com.rutaya.service.security.AuthInterceptor;
import com.rutaya.service.service.FavoritoService;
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
@RequestMapping("/api/favoritos")
public class FavoritoController {

    private final FavoritoService favoritoService;

    public FavoritoController(FavoritoService favoritoService) {
        this.favoritoService = favoritoService;
    }

    @GetMapping
    public ApiResponse<List<FavoritoDto>> listar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId) {
        return ApiResponse.ok(favoritoService.listar(usuarioId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<FavoritoDto> crear(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                           @Valid @RequestBody FavoritoRequest request) {
        return ApiResponse.ok(favoritoService.crear(usuarioId, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Map<String, String>> eliminar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                                      @PathVariable String id) {
        favoritoService.eliminar(usuarioId, id);
        return ApiResponse.ok(Map.of("id", id));
    }
}
