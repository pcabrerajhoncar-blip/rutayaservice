package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

/** Tabla ruta_puntos: un punto del trazado de la ruta (la línea roja del mapa). */
@Entity
@Table(name = "ruta_puntos")
@IdClass(RutaPuntoId.class)
public class RutaPunto {

    @Id
    @Column(name = "ruta_id")
    private Integer rutaId;

    @Id
    @Column(name = "orden")
    private Integer orden;

    @Column(name = "latitud", nullable = false)
    private double latitud;

    @Column(name = "longitud", nullable = false)
    private double longitud;

    protected RutaPunto() {
    }

    public Integer getRutaId() { return rutaId; }
    public Integer getOrden() { return orden; }
    public double getLatitud() { return latitud; }
    public double getLongitud() { return longitud; }
}
