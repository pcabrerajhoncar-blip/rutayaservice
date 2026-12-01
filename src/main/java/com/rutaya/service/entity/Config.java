package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla config: ajustes generales en pares clave/valor (ej.: datos_version). */
@Entity
@Table(name = "config")
public class Config {

    @Id
    @Column(name = "clave", length = 40)
    private String clave;

    @Column(name = "valor", nullable = false, length = 200)
    private String valor;

    protected Config() {
    }

    public String getClave() { return clave; }
    public String getValor() { return valor; }
}
