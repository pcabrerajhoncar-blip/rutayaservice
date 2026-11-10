package com.rutaya.service.repository;

import com.rutaya.service.entity.Viaje;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ViajeRepository extends JpaRepository<Viaje, String> {

    Optional<Viaje> findByIdAndUsuarioId(String id, String usuarioId);

    long countByUsuarioIdAndEstado(String usuarioId, String estado);

    /** Puede devolver null si no hay viajes. */
    @Query("select sum(v.minutos) from Viaje v where v.usuarioId = :u and v.estado = 'Finalizado'")
    Long sumaMinutos(@Param("u") String usuarioId);

    /** Puede devolver null si no hay viajes. */
    @Query("select sum(v.costo) from Viaje v where v.usuarioId = :u and v.estado = 'Finalizado'")
    java.math.BigDecimal sumaCosto(@Param("u") String usuarioId);

    @Modifying
    @Query("delete from Viaje v where v.usuarioId = :u")
    void borrarTodos(@Param("u") String usuarioId);
}
