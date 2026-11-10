package com.rutaya.service.repository;

import com.rutaya.service.entity.Contacto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ContactoRepository extends JpaRepository<Contacto, String> {

    List<Contacto> findByUsuarioIdOrderByCreadoAsc(String usuarioId);

    long countByUsuarioId(String usuarioId);

    Optional<Contacto> findByIdAndUsuarioId(String id, String usuarioId);
}
