package com.rutaya.service.repository;

import com.rutaya.service.entity.Favorito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoritoRepository extends JpaRepository<Favorito, String> {

    List<Favorito> findByUsuarioIdOrderByCreadoDesc(String usuarioId);

    long countByUsuarioId(String usuarioId);

    Optional<Favorito> findByIdAndUsuarioId(String id, String usuarioId);
}
