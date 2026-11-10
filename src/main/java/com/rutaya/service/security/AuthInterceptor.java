package com.rutaya.service.security;

import com.rutaya.service.exception.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

/** Revisa el encabezado "Authorization: Bearer <token>" y deja el id del usuario en la petición. */
public class AuthInterceptor implements HandlerInterceptor {

    public static final String ATRIBUTO = "usuarioId";

    private final JwtService jwt;

    public AuthInterceptor(JwtService jwt) {
        this.jwt = jwt;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String cabecera = request.getHeader("Authorization");
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            throw new UnauthorizedException("Debes iniciar sesión.");
        }
        String usuarioId = jwt.validar(cabecera.substring(7).trim());
        if (usuarioId == null) {
            throw new UnauthorizedException("Tu sesión venció. Inicia sesión de nuevo.");
        }
        request.setAttribute(ATRIBUTO, usuarioId);
        return true;
    }
}
