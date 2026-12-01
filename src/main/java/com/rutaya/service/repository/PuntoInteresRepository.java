package com.rutaya.service.repository;

import com.rutaya.service.entity.PuntoInteres;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PuntoInteresRepository extends JpaRepository<PuntoInteres, Integer> {

    List<PuntoInteres> findByActivoTrueOrderByNombreAsc();
}
