package com.rutaya.service.repository;

import com.rutaya.service.entity.ReporteConfirmacion;
import com.rutaya.service.entity.ReporteConfirmacionId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ReporteConfirmacionRepository extends JpaRepository<ReporteConfirmacion, ReporteConfirmacionId> {

    /** [reporteId, cantidad] para los reportes dados. */
    @Query("select c.reporteId, count(c) from ReporteConfirmacion c where c.reporteId in :ids group by c.reporteId")
    List<Object[]> contar(@Param("ids") Collection<String> ids);

    @Query("select c.reporteId from ReporteConfirmacion c where c.usuarioId = :u and c.reporteId in :ids")
    List<String> confirmadosPor(@Param("u") String usuarioId, @Param("ids") Collection<String> ids);
}
