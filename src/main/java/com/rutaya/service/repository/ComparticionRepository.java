package com.rutaya.service.repository;

import com.rutaya.service.entity.Comparticion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ComparticionRepository extends JpaRepository<Comparticion, String> {

    Optional<Comparticion> findByToken(String token);

    List<Comparticion> findByUsuarioIdAndActivoTrue(String usuarioId);
}
