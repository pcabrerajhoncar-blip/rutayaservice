package com.rutaya.service.service;

import com.rutaya.service.dto.ResumenDto;
import com.rutaya.service.dto.ViajeDto;
import com.rutaya.service.dto.ViajeRequest;
import com.rutaya.service.entity.Viaje;
import com.rutaya.service.exception.BadRequestException;
import com.rutaya.service.exception.ConflictException;
import com.rutaya.service.exception.NotFoundException;
import com.rutaya.service.repository.RutaRepository;
import com.rutaya.service.repository.ViajeRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ViajeService {

    private static final int MAX_LIMIT = 50;

    private final ViajeRepository viajeRepository;
    private final RutaRepository rutaRepository;

    @PersistenceContext
    private EntityManager em;

    public ViajeService(ViajeRepository viajeRepository, RutaRepository rutaRepository) {
        this.viajeRepository = viajeRepository;
        this.rutaRepository = rutaRepository;
    }

    /** Guarda un viaje terminado. Si el id ya existe para esta cuenta, lo actualiza (no se duplica). */
    @Transactional
    public ViajeDto guardar(String usuarioId, ViajeRequest r) {
        Integer rutaId = r.rutaId();
        if (rutaId != null && !rutaRepository.existsById(rutaId)) {
            rutaId = null; // la ruta pudo haberse retirado: el viaje se conserva igual
        }
        String id = Validar.uuidOpcional(r.id());

        long creado = System.currentTimeMillis();
        Viaje existente = viajeRepository.findById(id).orElse(null);
        if (existente != null) {
            if (!existente.getUsuarioId().equals(usuarioId)) {
                throw new ConflictException("Ese identificador de viaje ya está en uso.");
            }
            creado = existente.getCreado();
        }

        Viaje viaje = new Viaje(id, usuarioId, rutaId, r.rutaNombre().trim(), r.tipoTransporte(),
                r.origen(), r.destino(), r.paraderoSubida(), r.paraderoBajada(), r.costo(), r.minutos(),
                Fechas.aMillis(r.inicio()), Fechas.aMillis(r.fin()), r.estado(), creado);
        return ViajeDto.de(viajeRepository.save(viaje));
    }

    /** Historial paginado (más reciente primero): offset = cuántos saltar, limit = cuántos traer (1 a 50). */
    @Transactional(readOnly = true)
    public List<ViajeDto> listar(String usuarioId, int offset, int limit) {
        if (offset < 0) {
            throw new BadRequestException("El parámetro 'offset' no puede ser negativo.");
        }
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BadRequestException("El parámetro 'limit' debe estar entre 1 y " + MAX_LIMIT + ".");
        }
        List<Viaje> viajes = em.createQuery(
                        "select v from Viaje v where v.usuarioId = :u order by v.creado desc, v.id asc",
                        Viaje.class)
                .setParameter("u", usuarioId)
                .setFirstResult(offset)
                .setMaxResults(limit)
                .getResultList();
        return viajes.stream().map(ViajeDto::de).toList();
    }

    @Transactional(readOnly = true)
    public ViajeDto obtener(String usuarioId, String id) {
        return viajeRepository.findByIdAndUsuarioId(id, usuarioId)
                .map(ViajeDto::de)
                .orElseThrow(() -> new NotFoundException("No se encontró el viaje."));
    }

    @Transactional
    public void eliminar(String usuarioId, String id) {
        Viaje v = viajeRepository.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new NotFoundException("No se encontró el viaje."));
        viajeRepository.delete(v);
    }

    @Transactional
    public void eliminarTodos(String usuarioId) {
        viajeRepository.borrarTodos(usuarioId);
    }

    @Transactional(readOnly = true)
    public ResumenDto resumen(String usuarioId) {
        long viajes = viajeRepository.countByUsuarioIdAndEstado(usuarioId, "Finalizado");
        Long minutos = viajeRepository.sumaMinutos(usuarioId);
        BigDecimal gasto = viajeRepository.sumaCosto(usuarioId);
        List<com.rutaya.service.dto.ComunidadDto.UsoRuta> top = viajeRepository.rutasMasUsadas(usuarioId).stream()
                .limit(3)
                .map(f -> new com.rutaya.service.dto.ComunidadDto.UsoRuta((String) f[0], ((Number) f[1]).longValue()))
                .toList();
        return new ResumenDto(viajes, minutos == null ? 0 : minutos, gasto == null ? BigDecimal.ZERO : gasto, top);
    }
}
