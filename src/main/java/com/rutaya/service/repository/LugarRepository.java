package com.rutaya.service.repository;

import com.rutaya.service.entity.Lugar;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LugarRepository extends JpaRepository<Lugar, String> {

    List<Lugar> findByUsuarioIdOrderByCreadoAsc(String usuarioId);

    long countByUsuarioId(String usuarioId);

    Optional<Lugar> findByIdAndUsuarioId(String id, String usuarioId);

    List<Lugar> findByUsuarioIdAndTipo(String usuarioId, String tipo);
}
