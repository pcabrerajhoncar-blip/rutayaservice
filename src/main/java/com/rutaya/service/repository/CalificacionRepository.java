package com.rutaya.service.repository;

import com.rutaya.service.entity.Calificacion;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CalificacionRepository extends JpaRepository<Calificacion, String> {

    Optional<Calificacion> findByUsuarioIdAndRutaId(String usuarioId, Integer rutaId);

    List<Calificacion> findByUsuarioId(String usuarioId);

    /** [rutaId, promedio, cantidad] de todas las rutas con calificaciones. */
    @Query("select c.rutaId, avg(c.estrellas), count(c) from Calificacion c group by c.rutaId")
    List<Object[]> resumenPorRuta();

    /** [estrellas, cantidad] de una ruta. */
    @Query("select c.estrellas, count(c) from Calificacion c where c.rutaId = :r group by c.estrellas")
    List<Object[]> distribucion(@Param("r") Integer rutaId);

    /** Comentarios (no vacíos) más recientes de una ruta. */
    @Query("select c from Calificacion c where c.rutaId = :r and c.comentario is not null and c.comentario <> '' order by c.actualizado desc")
    List<Calificacion> comentarios(@Param("r") Integer rutaId, Pageable page);
}
