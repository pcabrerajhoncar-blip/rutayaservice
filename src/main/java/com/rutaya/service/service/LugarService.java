package com.rutaya.service.service;

import com.rutaya.service.dto.LugarDto;
import com.rutaya.service.dto.LugarRequest;
import com.rutaya.service.entity.Lugar;
import com.rutaya.service.exception.BadRequestException;
import com.rutaya.service.exception.NotFoundException;
import com.rutaya.service.repository.LugarRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Lugares guardados. "casa" y "trabajo" son únicos: guardar uno nuevo reemplaza al anterior. */
@Service
public class LugarService {

    private static final int MAXIMO = 20;

    private final LugarRepository lugarRepository;

    public LugarService(LugarRepository lugarRepository) {
        this.lugarRepository = lugarRepository;
    }

    @Transactional(readOnly = true)
    public List<LugarDto> listar(String usuarioId) {
        return lugarRepository.findByUsuarioIdOrderByCreadoAsc(usuarioId).stream().map(LugarDto::de).toList();
    }

    @Transactional
    public LugarDto guardar(String usuarioId, LugarRequest r) {
        if (!"otro".equals(r.tipo())) {
            lugarRepository.deleteAll(lugarRepository.findByUsuarioIdAndTipo(usuarioId, r.tipo()));
            lugarRepository.flush();
        }
        if (lugarRepository.countByUsuarioId(usuarioId) >= MAXIMO) {
            throw new BadRequestException("Llegaste al máximo de " + MAXIMO + " lugares.");
        }
        Lugar l = new Lugar(UUID.randomUUID().toString(), usuarioId, r.tipo(), r.nombre().trim(), r.direccion(),
                r.latitud(), r.longitud(), System.currentTimeMillis());
        return LugarDto.de(lugarRepository.save(l));
    }

    @Transactional
    public void eliminar(String usuarioId, String id) {
        Lugar l = lugarRepository.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new NotFoundException("No se encontró el lugar."));
        lugarRepository.delete(l);
    }
}
