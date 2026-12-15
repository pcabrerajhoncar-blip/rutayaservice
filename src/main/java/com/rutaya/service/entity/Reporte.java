package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla reportes: avisos de la comunidad (tráfico, desvío, combi llena...). Caducan solos (columna vence). */
@Entity
@Table(name = "reportes")
public class Reporte {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "usuario_id", nullable = false, length = 36)
    private String usuarioId;

    @Column(name = "ruta_id")
    private Integer rutaId;

    @Column(name = "paradero_id")
    private Integer paraderoId;

    @Column(name = "tipo", nullable = false, length = 20)
    private String tipo;

    @Column(name = "descripcion", length = 300)
    private String descripcion;

    @Column(name = "latitud")
    private Double latitud;

    @Column(name = "longitud")
    private Double longitud;

    @Column(name = "estado", nullable = false, length = 12)
    private String estado;

    @Column(name = "vence", nullable = false)
    @Convert(converter = MillisAFecha.class)
    private long vence;

    @Column(name = "creado", nullable = false)
    @Convert(converter = MillisAFecha.class)
    private long creado;

    protected Reporte() {
    }

    public Reporte(String id, String usuarioId, Integer rutaId, Integer paraderoId, String tipo, String descripcion,
                   Double latitud, Double longitud, long vence, long creado) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.rutaId = rutaId;
        this.paraderoId = paraderoId;
        this.tipo = tipo;
        this.descripcion = descripcion;
        this.latitud = latitud;
        this.longitud = longitud;
        this.estado = "activo";
        this.vence = vence;
        this.creado = creado;
    }

    public String getId() { return id; }
    public String getUsuarioId() { return usuarioId; }
    public Integer getRutaId() { return rutaId; }
    public Integer getParaderoId() { return paraderoId; }
    public String getTipo() { return tipo; }
    public String getDescripcion() { return descripcion; }
    public Double getLatitud() { return latitud; }
    public Double getLongitud() { return longitud; }
    public String getEstado() { return estado; }
    public long getVence() { return vence; }
    public long getCreado() { return creado; }
}
