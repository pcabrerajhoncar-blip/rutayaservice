package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla puntos_interes: lugares populares (universidades, mercados, hospitales...). */
@Entity
@Table(name = "puntos_interes")
public class PuntoInteres {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Column(name = "categoria", nullable = false, length = 20)
    private String categoria;

    @Column(name = "direccion", length = 200)
    private String direccion;

    @Column(name = "latitud", nullable = false)
    private double latitud;

    @Column(name = "longitud", nullable = false)
    private double longitud;

    @Column(name = "activo", nullable = false)
    private boolean activo;

    protected PuntoInteres() {
    }

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public String getCategoria() { return categoria; }
    public String getDireccion() { return direccion; }
    public double getLatitud() { return latitud; }
    public double getLongitud() { return longitud; }
    public boolean isActivo() { return activo; }
}
