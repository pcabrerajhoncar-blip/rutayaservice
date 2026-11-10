package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla favoritos: rutas guardadas por cada cuenta. */
@Entity
@Table(name = "favoritos")
public class Favorito {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "usuario_id", nullable = false, length = 36)
    private String usuarioId;

    @Column(name = "ruta_id", nullable = false)
    private Integer rutaId;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Column(name = "origen_texto", length = 200)
    private String origenTexto;

    @Column(name = "destino_texto", length = 200)
    private String destinoTexto;

    @Column(name = "origen_lat", nullable = false)
    private double origenLat;

    @Column(name = "origen_lng", nullable = false)
    private double origenLng;

    @Column(name = "destino_lat", nullable = false)
    private double destinoLat;

    @Column(name = "destino_lng", nullable = false)
    private double destinoLng;

    @Column(name = "creado", nullable = false)
    @Convert(converter = MillisAFecha.class)
    private long creado;

    protected Favorito() {
    }

    public Favorito(String id, String usuarioId, Integer rutaId, String nombre, String origenTexto,
                    String destinoTexto, double origenLat, double origenLng, double destinoLat,
                    double destinoLng, long creado) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.rutaId = rutaId;
        this.nombre = nombre;
        this.origenTexto = origenTexto;
        this.destinoTexto = destinoTexto;
        this.origenLat = origenLat;
        this.origenLng = origenLng;
        this.destinoLat = destinoLat;
        this.destinoLng = destinoLng;
        this.creado = creado;
    }

    public String getId() { return id; }
    public String getUsuarioId() { return usuarioId; }
    public Integer getRutaId() { return rutaId; }
    public String getNombre() { return nombre; }
    public String getOrigenTexto() { return origenTexto; }
    public String getDestinoTexto() { return destinoTexto; }
    public double getOrigenLat() { return origenLat; }
    public double getOrigenLng() { return origenLng; }
    public double getDestinoLat() { return destinoLat; }
    public double getDestinoLng() { return destinoLng; }
    public long getCreado() { return creado; }
}
