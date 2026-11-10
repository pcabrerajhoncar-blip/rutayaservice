package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** Tabla viajes: historial de viajes de cada cuenta. */
@Entity
@Table(name = "viajes")
public class Viaje {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "usuario_id", nullable = false, length = 36)
    private String usuarioId;

    @Column(name = "ruta_id")
    private Integer rutaId;

    @Column(name = "ruta_nombre", nullable = false, length = 120)
    private String rutaNombre;

    @Column(name = "tipo_transporte", length = 40)
    private String tipoTransporte;

    @Column(name = "origen", length = 200)
    private String origen;

    @Column(name = "destino", length = 200)
    private String destino;

    @Column(name = "paradero_subida", length = 120)
    private String paraderoSubida;

    @Column(name = "paradero_bajada", length = 120)
    private String paraderoBajada;

    @Column(name = "costo", precision = 6, scale = 2)
    private BigDecimal costo;

    @Column(name = "minutos")
    private Integer minutos;

    /** Fecha y hora de inicio/fin (en la base es una fecha; aquí, milisegundos). */
    @Column(name = "inicio")
    @Convert(converter = MillisAFecha.class)
    private Long inicio;

    @Column(name = "fin")
    @Convert(converter = MillisAFecha.class)
    private Long fin;

    @Column(name = "estado", nullable = false, length = 20)
    private String estado;

    /** Cuándo se guardó el viaje (fecha en la base); sirve para ordenar el historial. */
    @Column(name = "creado", nullable = false)
    @Convert(converter = MillisAFecha.class)
    private long creado;

    protected Viaje() {
    }

    public Viaje(String id, String usuarioId, Integer rutaId, String rutaNombre, String tipoTransporte,
                 String origen, String destino, String paraderoSubida, String paraderoBajada,
                 BigDecimal costo, Integer minutos, Long inicio, Long fin, String estado, long creado) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.rutaId = rutaId;
        this.rutaNombre = rutaNombre;
        this.tipoTransporte = tipoTransporte;
        this.origen = origen;
        this.destino = destino;
        this.paraderoSubida = paraderoSubida;
        this.paraderoBajada = paraderoBajada;
        this.costo = costo;
        this.minutos = minutos;
        this.inicio = inicio;
        this.fin = fin;
        this.estado = estado;
        this.creado = creado;
    }

    public String getId() { return id; }
    public String getUsuarioId() { return usuarioId; }
    public Integer getRutaId() { return rutaId; }
    public String getRutaNombre() { return rutaNombre; }
    public String getTipoTransporte() { return tipoTransporte; }
    public String getOrigen() { return origen; }
    public String getDestino() { return destino; }
    public String getParaderoSubida() { return paraderoSubida; }
    public String getParaderoBajada() { return paraderoBajada; }
    public BigDecimal getCosto() { return costo; }
    public Integer getMinutos() { return minutos; }
    public Long getInicio() { return inicio; }
    public Long getFin() { return fin; }
    public String getEstado() { return estado; }
    public long getCreado() { return creado; }
}
