package com.rutaya.service.service;

import com.rutaya.service.dto.DatosDto;
import com.rutaya.service.entity.Config;
import com.rutaya.service.entity.Paradero;
import com.rutaya.service.entity.Ruta;
import com.rutaya.service.entity.RutaParadero;
import com.rutaya.service.entity.RutaPunto;
import com.rutaya.service.repository.ConfigRepository;
import com.rutaya.service.repository.EmpresaRepository;
import com.rutaya.service.repository.PuntoInteresRepository;
import com.rutaya.service.repository.RutaParaderoRepository;
import com.rutaya.service.repository.RutaPuntoRepository;
import com.rutaya.service.repository.RutaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Arma el paquete de datos que descarga el teléfono (rutas, paraderos, trazados, empresas y lugares populares).
 * Se guarda en memoria y solo se vuelve a armar cuando cambia config.datos_version (al cargar rutas nuevas).
 */
@Service
public class DatosService {

    public static final String CLAVE_VERSION = "datos_version";

    private final ConfigRepository configRepository;
    private final RutaRepository rutaRepository;
    private final RutaParaderoRepository rutaParaderoRepository;
    private final RutaPuntoRepository rutaPuntoRepository;
    private final EmpresaRepository empresaRepository;
    private final PuntoInteresRepository puntoInteresRepository;

    private volatile DatosDto cache;

    public DatosService(ConfigRepository configRepository,
                        RutaRepository rutaRepository,
                        RutaParaderoRepository rutaParaderoRepository,
                        RutaPuntoRepository rutaPuntoRepository,
                        EmpresaRepository empresaRepository,
                        PuntoInteresRepository puntoInteresRepository) {
        this.configRepository = configRepository;
        this.rutaRepository = rutaRepository;
        this.rutaParaderoRepository = rutaParaderoRepository;
        this.rutaPuntoRepository = rutaPuntoRepository;
        this.empresaRepository = empresaRepository;
        this.puntoInteresRepository = puntoInteresRepository;
    }

    /** Versión actual de los datos de transporte ("0" si nunca se cargaron rutas). */
    @Transactional(readOnly = true)
    public String version() {
        return configRepository.findById(CLAVE_VERSION).map(Config::getValor).orElse("0");
    }

    @Transactional(readOnly = true)
    public DatosDto datos() {
        String version = version();
        DatosDto guardado = cache;
        if (guardado != null && guardado.version().equals(version)) {
            return guardado;
        }
        DatosDto nuevo = armar(version);
        cache = nuevo;
        return nuevo;
    }

    private DatosDto armar(String version) {
        List<Ruta> rutas = rutaRepository.findAllByOrderByIdAsc();
        List<Integer> ids = rutas.stream().map(Ruta::getId).toList();

        // paraderos (cada uno una sola vez) y paraderos de cada ruta, en orden
        Map<Integer, DatosDto.ParaderoItem> paraderos = new LinkedHashMap<>();
        Map<Integer, List<Integer[]>> paraderosPorRuta = new HashMap<>();
        if (!ids.isEmpty()) {
            for (RutaParadero rp : rutaParaderoRepository.findByRutaIds(ids)) {
                Paradero p = rp.getParadero();
                paraderos.computeIfAbsent(p.getId(), k -> new DatosDto.ParaderoItem(
                        p.getId(), p.getNombre(), p.getDireccion(), p.getLatitud(), p.getLongitud()));
                paraderosPorRuta.computeIfAbsent(rp.getRutaId(), k -> new ArrayList<>())
                        .add(new Integer[]{p.getId(), rp.getMinutosDesdeInicio()});
            }
        }

        Map<Integer, List<double[]>> trazados = new HashMap<>();
        if (!ids.isEmpty()) {
            for (RutaPunto pt : rutaPuntoRepository.findByRutaIdInOrderByRutaIdAscOrdenAsc(ids)) {
                trazados.computeIfAbsent(pt.getRutaId(), k -> new ArrayList<>())
                        .add(new double[]{pt.getLatitud(), pt.getLongitud()});
            }
        }

        List<DatosDto.RutaItem> items = new ArrayList<>();
        for (Ruta r : rutas) {
            items.add(new DatosDto.RutaItem(
                    r.getId(), r.getNombre(), r.getTipoTransporte(), r.getDescripcion(), r.getEmpresaId(),
                    r.getColor(), r.getModalidad(), r.isEsCircular(), r.getMinutosVuelta(), r.getFrecuenciaMin(),
                    r.getPrecio(), r.getPrecioMedio(), hora(r.getHoraInicio()), hora(r.getHoraFin()),
                    paraderosPorRuta.getOrDefault(r.getId(), List.of()),
                    trazados.getOrDefault(r.getId(), List.of())));
        }

        List<DatosDto.EmpresaItem> empresas = empresaRepository.findAllByOrderByNombreAsc().stream()
                .map(e -> new DatosDto.EmpresaItem(e.getId(), e.getNombre(), e.getTelefono(), e.getDescripcion()))
                .toList();
        List<DatosDto.PuntoItem> puntos = puntoInteresRepository.findByActivoTrueOrderByNombreAsc().stream()
                .map(p -> new DatosDto.PuntoItem(p.getId(), p.getNombre(), p.getCategoria(), p.getDireccion(),
                        p.getLatitud(), p.getLongitud()))
                .toList();

        return new DatosDto(version, empresas, new ArrayList<>(paraderos.values()), items, puntos);
    }

    /** "05:30:00" -> "05:30". */
    private static String hora(String t) {
        if (t == null || t.isBlank()) {
            return null;
        }
        return t.length() >= 5 ? t.substring(0, 5) : t;
    }
}
