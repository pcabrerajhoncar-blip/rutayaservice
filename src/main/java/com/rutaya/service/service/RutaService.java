package com.rutaya.service.service;

import com.rutaya.service.dto.ParaderoDto;
import com.rutaya.service.dto.RutaTrazadoDto;
import com.rutaya.service.entity.Ruta;
import com.rutaya.service.entity.RutaParadero;
import com.rutaya.service.entity.RutaPunto;
import com.rutaya.service.exception.BadRequestException;
import com.rutaya.service.repository.RutaParaderoRepository;
import com.rutaya.service.repository.RutaPuntoRepository;
import com.rutaya.service.repository.RutaRepository;
import com.rutaya.service.security.GeoUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RutaService {

    private static final double RADIO_MIN_M = 100;
    private static final double RADIO_MAX_M = 3000;

    private final RutaRepository rutaRepository;
    private final RutaParaderoRepository rutaParaderoRepository;
    private final RutaPuntoRepository rutaPuntoRepository;

    public RutaService(RutaRepository rutaRepository,
                       RutaParaderoRepository rutaParaderoRepository,
                       RutaPuntoRepository rutaPuntoRepository) {
        this.rutaRepository = rutaRepository;
        this.rutaParaderoRepository = rutaParaderoRepository;
        this.rutaPuntoRepository = rutaPuntoRepository;
    }

    /** Todas las rutas con sus paraderos y su trazado (3 consultas en total, sin importar cuántas rutas haya). */
    @Transactional(readOnly = true)
    public List<RutaTrazadoDto> trazados() {
        List<Ruta> rutas = rutaRepository.findAllByOrderByIdAsc();
        if (rutas.isEmpty()) {
            return List.of();
        }
        List<Integer> ids = rutas.stream().map(Ruta::getId).toList();
        return armar(rutas, agruparParaderos(rutaParaderoRepository.findByRutaIds(ids)));
    }

    /**
     * Solo las rutas que tienen al menos un paradero a menos de {@code radioM} metros del origen Y al menos
     * uno a menos de {@code radioM} del destino. El trazado (lo pesado) solo se carga para esas rutas.
     */
    @Transactional(readOnly = true)
    public List<RutaTrazadoDto> cercanas(double origenLat, double origenLng,
                                         double destinoLat, double destinoLng, double radioM) {
        validarCoordenadas(origenLat, origenLng);
        validarCoordenadas(destinoLat, destinoLng);
        if (radioM < RADIO_MIN_M || radioM > RADIO_MAX_M) {
            throw new BadRequestException("El parámetro 'radio' debe estar entre "
                    + (int) RADIO_MIN_M + " y " + (int) RADIO_MAX_M + " metros.");
        }

        Map<Integer, List<ParaderoDto>> paraderosPorRuta = agruparParaderos(rutaParaderoRepository.findAllConParadero());
        Set<Integer> elegidas = new HashSet<>();
        for (Map.Entry<Integer, List<ParaderoDto>> e : paraderosPorRuta.entrySet()) {
            boolean cercaOrigen = false;
            boolean cercaDestino = false;
            for (ParaderoDto p : e.getValue()) {
                if (!cercaOrigen && GeoUtil.distanciaM(origenLat, origenLng, p.latitud(), p.longitud()) <= radioM) {
                    cercaOrigen = true;
                }
                if (!cercaDestino && GeoUtil.distanciaM(destinoLat, destinoLng, p.latitud(), p.longitud()) <= radioM) {
                    cercaDestino = true;
                }
                if (cercaOrigen && cercaDestino) {
                    break;
                }
            }
            if (cercaOrigen && cercaDestino) {
                elegidas.add(e.getKey());
            }
        }
        if (elegidas.isEmpty()) {
            return List.of();
        }
        List<Ruta> rutas = rutaRepository.findAllByOrderByIdAsc().stream()
                .filter(r -> elegidas.contains(r.getId())).toList();
        return armar(rutas, paraderosPorRuta);
    }

    private static void validarCoordenadas(double lat, double lng) {
        if (Double.isNaN(lat) || Double.isNaN(lng) || lat < -90 || lat > 90 || lng < -180 || lng > 180) {
            throw new BadRequestException("Las coordenadas indicadas no son válidas.");
        }
    }

    private static Map<Integer, List<ParaderoDto>> agruparParaderos(List<RutaParadero> filas) {
        Map<Integer, List<ParaderoDto>> mapa = new HashMap<>();
        for (RutaParadero rp : filas) {
            mapa.computeIfAbsent(rp.getRutaId(), k -> new ArrayList<>()).add(new ParaderoDto(
                    rp.getParadero().getId(),
                    rp.getParadero().getNombre(),
                    rp.getParadero().getDireccion(),
                    rp.getParadero().getLatitud(),
                    rp.getParadero().getLongitud(),
                    rp.getOrden(),
                    rp.getMinutosDesdeInicio()));
        }
        return mapa;
    }

    private List<RutaTrazadoDto> armar(List<Ruta> rutas, Map<Integer, List<ParaderoDto>> paraderosPorRuta) {
        List<Integer> ids = rutas.stream().map(Ruta::getId).toList();
        Map<Integer, List<double[]>> trazadoPorRuta = new HashMap<>();
        for (RutaPunto p : rutaPuntoRepository.findByRutaIdInOrderByRutaIdAscOrdenAsc(ids)) {
            trazadoPorRuta.computeIfAbsent(p.getRutaId(), k -> new ArrayList<>())
                    .add(new double[]{p.getLatitud(), p.getLongitud()});
        }
        List<RutaTrazadoDto> resultado = new ArrayList<>();
        for (Ruta r : rutas) {
            resultado.add(new RutaTrazadoDto(
                    r.getId(), r.getNombre(), r.getTipoTransporte(), r.getDescripcion(), r.isEsCircular(),
                    r.getMinutosVuelta(), r.getFrecuenciaMin(), r.getPrecio(),
                    paraderosPorRuta.getOrDefault(r.getId(), List.of()),
                    trazadoPorRuta.getOrDefault(r.getId(), List.of())));
        }
        return resultado;
    }
}
