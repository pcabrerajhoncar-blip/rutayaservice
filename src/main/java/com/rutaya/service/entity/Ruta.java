package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** Tabla rutas: una ruta de transporte (por ahora, combis circulares). */
@Entity
@Table(name = "rutas")
public class Ruta {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Column(name = "tipo_transporte", nullable = false, length = 40)
    private String tipoTransporte;

    @Column(name = "descripcion", length = 255)
    private String descripcion;

    @Column(name = "es_circular", nullable = false)
    private boolean esCircular;

    @Column(name = "minutos_vuelta")
    private Integer minutosVuelta;

    @Column(name = "frecuencia_min")
    private Integer frecuenciaMin;

    @Column(name = "precio", precision = 6, scale = 2)
    private BigDecimal precio;

    protected Ruta() {
    }

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public String getTipoTransporte() { return tipoTransporte; }
    public String getDescripcion() { return descripcion; }
    public boolean isEsCircular() { return esCircular; }
    public Integer getMinutosVuelta() { return minutosVuelta; }
    public Integer getFrecuenciaMin() { return frecuenciaMin; }
    public BigDecimal getPrecio() { return precio; }
}
