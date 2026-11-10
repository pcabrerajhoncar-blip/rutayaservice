package com.rutaya.service.repository;

import com.rutaya.service.entity.RutaPunto;
import com.rutaya.service.entity.RutaPuntoId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface RutaPuntoRepository extends JpaRepository<RutaPunto, RutaPuntoId> {

    List<RutaPunto> findByRutaIdInOrderByRutaIdAscOrdenAsc(Collection<Integer> rutaIds);
}
