package com.rutaya.service.service;

import com.rutaya.service.dto.CompartirDto;
import com.rutaya.service.dto.CompartirRequest;
import com.rutaya.service.dto.SeguimientoDto;
import com.rutaya.service.dto.UbicacionRequest;
import com.rutaya.service.entity.Comparticion;
import com.rutaya.service.entity.Usuario;
import com.rutaya.service.exception.NotFoundException;
import com.rutaya.service.exception.UnauthorizedException;
import com.rutaya.service.repository.ComparticionRepository;
import com.rutaya.service.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

/**
 * Ubicación compartida por enlace. El enlace (token) es largo y aleatorio; solo quien lo recibe puede verlo.
 * Al terminar el viaje se borra la ubicación guardada.
 */
@Service
public class CompartirService {

    private final ComparticionRepository comparticionRepository;
    private final UsuarioRepository usuarioRepository;
    private final SecureRandom random = new SecureRandom();

    public CompartirService(ComparticionRepository comparticionRepository, UsuarioRepository usuarioRepository) {
        this.comparticionRepository = comparticionRepository;
        this.usuarioRepository = usuarioRepository;
    }

    private String nuevoToken() {
        byte[] b = new byte[24];
        random.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b); // 32 caracteres
    }

    @Transactional
    public CompartirDto iniciar(String usuarioId, CompartirRequest r) {
        Usuario u = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new UnauthorizedException("La cuenta ya no existe. Inicia sesión de nuevo."));
        long ahora = System.currentTimeMillis();
        // Un usuario solo comparte un viaje a la vez: se cierran los anteriores
        for (Comparticion anterior : comparticionRepository.findByUsuarioIdAndActivoTrue(usuarioId)) {
            anterior.terminar(ahora);
        }
        Comparticion c = new Comparticion(UUID.randomUUID().toString(), nuevoToken(), usuarioId, u.getNombre(),
                r.rutaNombre(), r.destino(), r.lat(), r.lng(), ahora);
        comparticionRepository.save(c);
        return new CompartirDto(c.getToken(), "/seguir.html?t=" + c.getToken());
    }

    private Comparticion propia(String usuarioId, String token) {
        Comparticion c = comparticionRepository.findByToken(token)
                .orElseThrow(() -> new NotFoundException("No se encontró el viaje compartido."));
        if (!c.getUsuarioId().equals(usuarioId)) {
            throw new NotFoundException("No se encontró el viaje compartido.");
        }
        return c;
    }

    @Transactional
    public void actualizar(String usuarioId, String token, UbicacionRequest r) {
        Comparticion c = propia(usuarioId, token);
        if (!c.isActivo()) {
            throw new NotFoundException("Este viaje ya dejó de compartirse.");
        }
        c.actualizar(r.lat(), r.lng(), Boolean.TRUE.equals(r.sos()), System.currentTimeMillis());
    }

    @Transactional
    public void terminar(String usuarioId, String token) {
        propia(usuarioId, token).terminar(System.currentTimeMillis());
    }

    /** Público: lo consulta la página de seguimiento con solo el token. */
    @Transactional(readOnly = true)
    public SeguimientoDto ver(String token) {
        return comparticionRepository.findByToken(token)
                .map(SeguimientoDto::de)
                .orElseThrow(() -> new NotFoundException("Este enlace no existe o ya venció."));
    }
}
