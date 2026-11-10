package com.rutaya.service.controller;

import com.rutaya.service.dto.ApiResponse;
import com.rutaya.service.dto.AuthDto;
import com.rutaya.service.dto.LoginRequest;
import com.rutaya.service.dto.RegistroRequest;
import com.rutaya.service.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** POST /api/auth/registro -> crea la cuenta y devuelve el token (201). */
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AuthDto> registro(@Valid @RequestBody RegistroRequest request) {
        return ApiResponse.ok(authService.registrar(request));
    }

    /** POST /api/auth/login -> inicia sesión y devuelve el token. */
    @PostMapping("/login")
    public ApiResponse<AuthDto> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.ingresar(request));
    }
}
