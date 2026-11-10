package com.rutaya.service.repository;

import com.rutaya.service.entity.RutaParadero;
import com.rutaya.service.entity.RutaParaderoId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface RutaParaderoRepository extends JpaRepository<RutaParadero, RutaParaderoId> {

    /** Paraderos de varias rutas, con su paradero ya cargado, ordenados por ruta y por orden. */
    @Query("select rp from RutaParadero rp join fetch rp.paradero "
            + "where rp.rutaId in :ids order by rp.rutaId asc, rp.orden asc")
    List<RutaParadero> findByRutaIds(@Param("ids") Collection<Integer> ids);

    /** Todos los paraderos de todas las rutas (sin el trazado, que es lo pesado). */
    @Query("select rp from RutaParadero rp join fetch rp.paradero order by rp.rutaId asc, rp.orden asc")
    List<RutaParadero> findAllConParadero();
}
