package com.rutaya.service.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Crea el servicio de tokens y protege los endpoints que requieren cuenta. */
@Configuration
public class SecurityConfig implements WebMvcConfigurer {

    private final JwtService jwt;

    public SecurityConfig(@Value("${rutaya.jwt.secret}") String secreto,
                          @Value("${rutaya.jwt.dias:30}") long dias) {
        this.jwt = new JwtService(secreto, dias * 24 * 3600);
    }

    @Bean
    public JwtService jwtService() {
        return jwt;
    }

    @Bean
    public LoginThrottle loginThrottle() {
        return new LoginThrottle(5, 15 * 60 * 1000L);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor(jwt)).addPathPatterns(
                "/api/me", "/api/me/**",
                "/api/viajes", "/api/viajes/**",
                "/api/favoritos", "/api/favoritos/**",
                "/api/lugares", "/api/lugares/**",
                "/api/contactos", "/api/contactos/**",
                "/api/compartir", "/api/compartir/**");
    }
}
