package com.rutaya.service.service;

import com.rutaya.service.dto.ComunidadDto;
import com.rutaya.service.dto.NotaRequest;
import com.rutaya.service.dto.ReporteRequest;
import com.rutaya.service.entity.Calificacion;
import com.rutaya.service.entity.Reporte;
import com.rutaya.service.entity.ReporteConfirmacion;
import com.rutaya.service.entity.Usuario;
import com.rutaya.service.exception.BadRequestException;
import com.rutaya.service.exception.ConflictException;
import com.rutaya.service.exception.NotFoundException;
import com.rutaya.service.exception.TooManyRequestsException;
import com.rutaya.service.repository.CalificacionRepository;
import com.rutaya.service.repository.ReporteConfirmacionRepository;
import com.rutaya.service.repository.ReporteRepository;
import com.rutaya.service.repository.RutaRepository;
import com.rutaya.service.repository.UsuarioRepository;
import com.rutaya.service.repository.ViajeRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Calificaciones de rutas, reportes de la comunidad ("yo también lo vi") y uso de las rutas. */
@Service
public class ComunidadService {

    /** Tipos de reporte y cuántos minutos siguen vigentes. */
    private static final Map<String, Integer> VIGENCIA_MIN = Map.of(
            "trafico", 120, "desvio", 720, "llena", 60, "no_paso", 60, "seguridad", 360, "otro", 180);
    private static final int MAX_REPORTES_POR_DIA = 10;
    private static final long DIA_MS = 24L * 3600 * 1000;

    private final CalificacionRepository calificaciones;
    private final ReporteRepository reportes;
    private final ReporteConfirmacionRepository confirmaciones;
    private final RutaRepository rutas;
    private final UsuarioRepository usuarios;
    private final ViajeRepository viajes;

    public ComunidadService(CalificacionRepository calificaciones, ReporteRepository reportes,
                            ReporteConfirmacionRepository confirmaciones, RutaRepository rutas,
                            UsuarioRepository usuarios, ViajeRepository viajes) {
        this.calificaciones = calificaciones;
        this.reportes = reportes;
        this.confirmaciones = confirmaciones;
        this.rutas = rutas;
        this.usuarios = usuarios;
        this.viajes = viajes;
    }

    // ------------------------------------------------------------------ calificaciones

    @Transactional(readOnly = true)
    public List<ComunidadDto.RutaNota> notas() {
        List<ComunidadDto.RutaNota> out = new ArrayList<>();
        for (Object[] f : calificaciones.resumenPorRuta()) {
            out.add(new ComunidadDto.RutaNota((Integer) f[0], redondear(((Number) f[1]).doubleValue()), ((Number) f[2]).longValue()));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public ComunidadDto.DetalleNota detalle(Integer rutaId) {
        int[] dist = new int[5];
        long total = 0;
        double suma = 0;
        for (Object[] f : calificaciones.distribucion(rutaId)) {
            int estrellas = ((Number) f[0]).intValue();
            int cantidad = ((Number) f[1]).intValue();
            if (estrellas >= 1 && estrellas <= 5) {
                dist[estrellas - 1] = cantidad;
                total += cantidad;
                suma += (double) estrellas * cantidad;
            }
        }
        List<Calificacion> con = calificaciones.comentarios(rutaId, PageRequest.of(0, 20));
        Map<String, String> nombres = primerNombre(con.stream().map(Calificacion::getUsuarioId).toList());
        List<ComunidadDto.Comentario> comentarios = con.stream()
                .map(c -> new ComunidadDto.Comentario(nombres.getOrDefault(c.getUsuarioId(), "Pasajero"),
                        c.getEstrellas(), c.getComentario(), c.getActualizado()))
                .toList();
        return new ComunidadDto.DetalleNota(total == 0 ? 0 : redondear(suma / total), total, dist, comentarios);
    }

    @Transactional(readOnly = true)
    public List<ComunidadDto.MiNota> misNotas(String usuarioId) {
        return calificaciones.findByUsuarioId(usuarioId).stream()
                .map(c -> new ComunidadDto.MiNota(c.getRutaId(), c.getEstrellas(), c.getComentario()))
                .toList();
    }

    @Transactional
    public ComunidadDto.MiNota calificar(String usuarioId, Integer rutaId, NotaRequest r) {
        if (!rutas.existsById(rutaId)) {
            throw new NotFoundException("Esa ruta ya no existe.");
        }
        String comentario = r.comentario() == null || r.comentario().isBlank() ? null : r.comentario().trim();
        long ahora = System.currentTimeMillis();
        Calificacion c = calificaciones.findByUsuarioIdAndRutaId(usuarioId, rutaId).orElse(null);
        if (c == null) {
            c = new Calificacion(UUID.randomUUID().toString(), usuarioId, rutaId, (short) r.estrellas(), comentario, ahora);
        } else {
            c.actualizar((short) r.estrellas(), comentario, ahora);
        }
        calificaciones.save(c);
        return new ComunidadDto.MiNota(rutaId, r.estrellas(), comentario);
    }

    @Transactional
    public void quitarNota(String usuarioId, Integer rutaId) {
        calificaciones.findByUsuarioIdAndRutaId(usuarioId, rutaId).ifPresent(calificaciones::delete);
    }

    // ------------------------------------------------------------------ reportes

    /** Reportes vigentes. Con [usuarioId] (puede ser null) se marca cuáles confirmó y cuáles son suyos. */
    @Transactional(readOnly = true)
    public List<ComunidadDto.ReporteItem> reportesVigentes(String usuarioId) {
        List<Reporte> lista = reportes.vigentes(new java.sql.Timestamp(System.currentTimeMillis()), PageRequest.of(0, 100));
        if (lista.isEmpty()) {
            return List.of();
        }
        List<String> ids = lista.stream().map(Reporte::getId).toList();
        Map<String, Long> conteo = new HashMap<>();
        for (Object[] f : confirmaciones.contar(ids)) {
            conteo.put((String) f[0], ((Number) f[1]).longValue());
        }
        Set<String> mios = usuarioId == null ? Set.of() : new HashSet<>(confirmaciones.confirmadosPor(usuarioId, ids));
        return lista.stream().map(r -> new ComunidadDto.ReporteItem(
                r.getId(), r.getRutaId(), r.getTipo(), r.getDescripcion(), r.getLatitud(), r.getLongitud(),
                r.getCreado(), r.getVence(), conteo.getOrDefault(r.getId(), 0L),
                mios.contains(r.getId()), usuarioId != null && usuarioId.equals(r.getUsuarioId()))).toList();
    }

    @Transactional
    public void reportar(String usuarioId, ReporteRequest r) {
        String tipo = r.tipo().trim().toLowerCase();
        Integer minutos = VIGENCIA_MIN.get(tipo);
        if (minutos == null) {
            throw new BadRequestException("Ese tipo de reporte no existe.");
        }
        if (r.rutaId() != null && !rutas.existsById(r.rutaId())) {
            throw new NotFoundException("Esa ruta ya no existe.");
        }
        if ((r.lat() == null) != (r.lng() == null)) {
            throw new BadRequestException("La ubicación está incompleta.");
        }
        if (r.lat() != null && (r.lat() < -19 || r.lat() > 1 || r.lng() < -82 || r.lng() > -68)) {
            throw new BadRequestException("La ubicación está fuera de Perú.");
        }
        long ahora = System.currentTimeMillis();
        if (reportes.cuantosDesde(usuarioId, new java.sql.Timestamp(ahora - DIA_MS)) >= MAX_REPORTES_POR_DIA) {
            throw new TooManyRequestsException("Hiciste muchos reportes hoy. Intenta mañana.");
        }
        String descripcion = r.descripcion() == null || r.descripcion().isBlank() ? null : r.descripcion().trim();
        reportes.save(new Reporte(UUID.randomUUID().toString(), usuarioId, r.rutaId(), null, tipo, descripcion,
                r.lat(), r.lng(), ahora + minutos * 60_000L, ahora));
    }

    @Transactional
    public void confirmar(String usuarioId, String reporteId) {
        Reporte rep = reportes.findById(reporteId)
                .filter(x -> "activo".equals(x.getEstado()) && x.getVence() > System.currentTimeMillis())
                .orElseThrow(() -> new NotFoundException("Ese reporte ya caducó."));
        if (rep.getUsuarioId().equals(usuarioId)) {
            throw new BadRequestException("No puedes confirmar tu propio reporte.");
        }
        if (confirmaciones.existsById(new com.rutaya.service.entity.ReporteConfirmacionId(reporteId, usuarioId))) {
            throw new ConflictException("Ya confirmaste este reporte.");
        }
        confirmaciones.save(new ReporteConfirmacion(reporteId, usuarioId, System.currentTimeMillis()));
    }

    @Transactional
    public void borrarReporte(String usuarioId, String reporteId) {
        Reporte rep = reportes.findByIdAndUsuarioId(reporteId, usuarioId)
                .orElseThrow(() -> new NotFoundException("No se encontró el reporte."));
        reportes.delete(rep);
    }

    // ------------------------------------------------------------------ uso de rutas

    @Transactional(readOnly = true)
    public List<ComunidadDto.UsoRuta> usoGeneral() {
        return viajes.usoGeneral().stream().limit(20)
                .map(f -> new ComunidadDto.UsoRuta((String) f[0], ((Number) f[1]).longValue()))
                .toList();
    }

    // ------------------------------------------------------------------ ayudas

    private static double redondear(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    /** Solo el primer nombre (por privacidad). */
    private Map<String, String> primerNombre(List<String> ids) {
        Map<String, String> out = new HashMap<>();
        if (ids.isEmpty()) {
            return out;
        }
        for (Usuario u : usuarios.findAllById(ids)) {
            String n = u.getNombre() == null ? "" : u.getNombre().trim();
            out.put(u.getId(), n.isEmpty() ? "Pasajero" : n.split("\\s+")[0]);
        }
        return out;
    }
}
