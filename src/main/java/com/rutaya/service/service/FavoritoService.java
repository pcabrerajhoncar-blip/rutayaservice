package com.rutaya.service.service;

import com.rutaya.service.dto.FavoritoDto;
import com.rutaya.service.dto.FavoritoRequest;
import com.rutaya.service.entity.Favorito;
import com.rutaya.service.exception.BadRequestException;
import com.rutaya.service.exception.NotFoundException;
import com.rutaya.service.repository.FavoritoRepository;
import com.rutaya.service.repository.RutaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class FavoritoService {

    private static final int MAXIMO = 50;

    private final FavoritoRepository favoritoRepository;
    private final RutaRepository rutaRepository;

    public FavoritoService(FavoritoRepository favoritoRepository, RutaRepository rutaRepository) {
        this.favoritoRepository = favoritoRepository;
        this.rutaRepository = rutaRepository;
    }

    @Transactional(readOnly = true)
    public List<FavoritoDto> listar(String usuarioId) {
        return favoritoRepository.findByUsuarioIdOrderByCreadoDesc(usuarioId).stream().map(FavoritoDto::de).toList();
    }

    @Transactional
    public FavoritoDto crear(String usuarioId, FavoritoRequest r) {
        if (!rutaRepository.existsById(r.rutaId())) {
            throw new BadRequestException("La ruta indicada no existe.");
        }
        if (favoritoRepository.countByUsuarioId(usuarioId) >= MAXIMO) {
            throw new BadRequestException("Llegaste al máximo de " + MAXIMO + " favoritos.");
        }
        Favorito favorito = new Favorito(UUID.randomUUID().toString(), usuarioId, r.rutaId(), r.nombre().trim(),
                r.origenTexto(), r.destinoTexto(), r.origenLat(), r.origenLng(), r.destinoLat(), r.destinoLng(),
                System.currentTimeMillis());
        return FavoritoDto.de(favoritoRepository.save(favorito));
    }

    @Transactional
    public void eliminar(String usuarioId, String id) {
        Favorito favorito = favoritoRepository.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new NotFoundException("No se encontró el favorito."));
        favoritoRepository.delete(favorito);
    }
}
