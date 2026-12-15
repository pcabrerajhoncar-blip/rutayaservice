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

    /** [nombre de la ruta, cantidad de viajes] de una persona, las más usadas primero. */
    @Query("select v.rutaNombre, count(v) from Viaje v where v.usuarioId = :u and v.estado = 'Finalizado' group by v.rutaNombre order by count(v) desc")
    java.util.List<Object[]> rutasMasUsadas(@Param("u") String usuarioId);

    /** [nombre de la ruta, cantidad de viajes] de toda la comunidad. */
    @Query("select v.rutaNombre, count(v) from Viaje v where v.estado = 'Finalizado' group by v.rutaNombre order by count(v) desc")
    java.util.List<Object[]> usoGeneral();

    @Modifying
    @Query("delete from Viaje v where v.usuarioId = :u")
    void borrarTodos(@Param("u") String usuarioId);
}
