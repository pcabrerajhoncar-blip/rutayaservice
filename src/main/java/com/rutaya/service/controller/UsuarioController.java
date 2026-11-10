package com.rutaya.service.controller;

import com.rutaya.service.dto.ApiResponse;
import com.rutaya.service.dto.CambiarClaveRequest;
import com.rutaya.service.dto.PerfilRequest;
import com.rutaya.service.dto.UsuarioDto;
import com.rutaya.service.security.AuthInterceptor;
import com.rutaya.service.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/me")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public ApiResponse<UsuarioDto> ver(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId) {
        return ApiResponse.ok(usuarioService.ver(usuarioId));
    }

    @PutMapping
    public ApiResponse<UsuarioDto> cambiarNombre(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                                  @Valid @RequestBody PerfilRequest request) {
        return ApiResponse.ok(usuarioService.cambiarNombre(usuarioId, request));
    }

    @PostMapping("/clave")
    public ApiResponse<Map<String, Boolean>> cambiarClave(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                                           @Valid @RequestBody CambiarClaveRequest request) {
        usuarioService.cambiarClave(usuarioId, request);
        return ApiResponse.ok(Map.of("cambiada", true));
    }

    /** DELETE /api/me -> elimina la cuenta y TODOS sus datos. */
    @DeleteMapping
    public ApiResponse<Map<String, Boolean>> eliminar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId) {
        usuarioService.eliminar(usuarioId);
        return ApiResponse.ok(Map.of("eliminada", true));
    }
}
