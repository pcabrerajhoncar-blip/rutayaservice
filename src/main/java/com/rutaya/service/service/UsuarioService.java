package com.rutaya.service.service;

import com.rutaya.service.dto.CambiarClaveRequest;
import com.rutaya.service.dto.PerfilRequest;
import com.rutaya.service.dto.UsuarioDto;
import com.rutaya.service.entity.Usuario;
import com.rutaya.service.exception.UnauthorizedException;
import com.rutaya.service.repository.UsuarioRepository;
import com.rutaya.service.security.PasswordHasher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Perfil de la cuenta: ver, cambiar nombre, cambiar contraseña y eliminar la cuenta con todos sus datos. */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    private Usuario cargar(String usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new UnauthorizedException("La cuenta ya no existe. Inicia sesión de nuevo."));
    }

    @Transactional(readOnly = true)
    public UsuarioDto ver(String usuarioId) {
        return UsuarioDto.de(cargar(usuarioId));
    }

    @Transactional
    public UsuarioDto cambiarNombre(String usuarioId, PerfilRequest r) {
        Usuario u = cargar(usuarioId);
        u.setNombre(r.nombre().trim());
        return UsuarioDto.de(usuarioRepository.save(u));
    }

    @Transactional
    public void cambiarClave(String usuarioId, CambiarClaveRequest r) {
        Usuario u = cargar(usuarioId);
        if (!PasswordHasher.verificar(r.claveActual(), u.getClaveHash())) {
            throw new UnauthorizedException("La contraseña actual es incorrecta.");
        }
        u.setClaveHash(PasswordHasher.hash(r.claveNueva()));
        usuarioRepository.save(u);
    }

    /** Borra la cuenta; las claves foráneas ON DELETE CASCADE eliminan viajes, favoritos, lugares, contactos y enlaces. */
    @Transactional
    public void eliminar(String usuarioId) {
        usuarioRepository.deleteById(usuarioId);
    }
}
