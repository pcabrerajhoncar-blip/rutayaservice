package com.rutaya.service.repository;

import com.rutaya.service.entity.Reporte;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReporteRepository extends JpaRepository<Reporte, String> {

    /** Reportes que siguen vigentes (activos y sin vencer), los más recientes primero. */
    @Query(value = "select * from reportes where estado = 'activo' and vence > :ahora order by creado desc", nativeQuery = true)
    List<Reporte> vigentes(@Param("ahora") java.sql.Timestamp ahora, Pageable page);

    @Query(value = "select count(*) from reportes where usuario_id = :u and creado > :desde", nativeQuery = true)
    long cuantosDesde(@Param("u") String usuarioId, @Param("desde") java.sql.Timestamp desde);

    Optional<Reporte> findByIdAndUsuarioId(String id, String usuarioId);
}
