package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Tabla ruta_paraderos: qué paraderos tiene una ruta y en qué orden. */
@Entity
@Table(name = "ruta_paraderos")
@IdClass(RutaParaderoId.class)
public class RutaParadero {

    @Id
    @Column(name = "ruta_id")
    private Integer rutaId;

    @Id
    @Column(name = "orden")
    private Integer orden;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paradero_id", nullable = false)
    private Paradero paradero;

    @Column(name = "minutos_desde_inicio")
    private Integer minutosDesdeInicio;

    protected RutaParadero() {
    }

    public Integer getRutaId() { return rutaId; }
    public Integer getOrden() { return orden; }
    public Paradero getParadero() { return paradero; }
    public Integer getMinutosDesdeInicio() { return minutosDesdeInicio; }
}
