package com.rutaya.service.service;

import com.rutaya.service.dto.AuthDto;
import com.rutaya.service.dto.LoginRequest;
import com.rutaya.service.dto.RegistroRequest;
import com.rutaya.service.dto.UsuarioDto;
import com.rutaya.service.entity.Usuario;
import com.rutaya.service.exception.BadRequestException;
import com.rutaya.service.exception.ConflictException;
import com.rutaya.service.exception.TooManyRequestsException;
import com.rutaya.service.exception.UnauthorizedException;
import com.rutaya.service.repository.UsuarioRepository;
import com.rutaya.service.security.JwtService;
import com.rutaya.service.security.LoginThrottle;
import com.rutaya.service.security.PasswordHasher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/** Registro e inicio de sesión con correo y contraseña. */
@Service
public class AuthService {

    private static final Pattern CORREO = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    /** Hash de relleno: se verifica igual aunque el correo no exista, para no revelar qué correos están registrados. */
    private static final String HASH_FALSO = PasswordHasher.hash("relleno-no-valido");

    private final UsuarioRepository usuarioRepository;
    private final JwtService jwt;
    private final LoginThrottle throttle;

    public AuthService(UsuarioRepository usuarioRepository, JwtService jwt, LoginThrottle throttle) {
        this.usuarioRepository = usuarioRepository;
        this.jwt = jwt;
        this.throttle = throttle;
    }

    static String normalizarCorreo(String correo) {
        String c = correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
        if (!CORREO.matcher(c).matches()) {
            throw new BadRequestException("Escribe un correo válido.");
        }
        return c;
    }

    @Transactional
    public AuthDto registrar(RegistroRequest r) {
        String correo = normalizarCorreo(r.correo());
        if (usuarioRepository.existsByCorreo(correo)) {
            throw new ConflictException("Ya existe una cuenta con ese correo.");
        }
        Usuario u = new Usuario(UUID.randomUUID().toString(), correo, r.nombre().trim(),
                PasswordHasher.hash(r.clave()), System.currentTimeMillis());
        usuarioRepository.save(u);
        return new AuthDto(jwt.crear(u.getId()), UsuarioDto.de(u));
    }

    @Transactional(readOnly = true)
    public AuthDto ingresar(LoginRequest r) {
        String correo = r.correo() == null ? "" : r.correo().trim().toLowerCase(Locale.ROOT);
        if (throttle.bloqueado(correo)) {
            throw new TooManyRequestsException("Demasiados intentos. Espera unos minutos e inténtalo de nuevo.");
        }
        Usuario u = usuarioRepository.findByCorreo(correo).orElse(null);
        boolean valido = PasswordHasher.verificar(r.clave(), u != null ? u.getClaveHash() : HASH_FALSO);
        if (u == null || !valido) {
            throttle.falla(correo);
            throw new UnauthorizedException("Correo o contraseña incorrectos.");
        }
        throttle.exito(correo);
        return new AuthDto(jwt.crear(u.getId()), UsuarioDto.de(u));
    }
}
