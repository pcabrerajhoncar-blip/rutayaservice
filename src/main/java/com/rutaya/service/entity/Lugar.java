package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla lugares: sitios guardados por la cuenta (casa, trabajo u otro). */
@Entity
@Table(name = "lugares")
public class Lugar {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "usuario_id", nullable = false, length = 36)
    private String usuarioId;

    @Column(name = "tipo", nullable = false, length = 10)
    private String tipo;

    @Column(name = "nombre", nullable = false, length = 80)
    private String nombre;

    @Column(name = "direccion", length = 200)
    private String direccion;

    @Column(name = "latitud", nullable = false)
    private double latitud;

    @Column(name = "longitud", nullable = false)
    private double longitud;

    @Column(name = "creado", nullable = false)
    @Convert(converter = MillisAFecha.class)
    private long creado;

    protected Lugar() {
    }

    public Lugar(String id, String usuarioId, String tipo, String nombre, String direccion,
                 double latitud, double longitud, long creado) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.tipo = tipo;
        this.nombre = nombre;
        this.direccion = direccion;
        this.latitud = latitud;
        this.longitud = longitud;
        this.creado = creado;
    }

    public String getId() { return id; }
    public String getUsuarioId() { return usuarioId; }
    public String getTipo() { return tipo; }
    public String getNombre() { return nombre; }
    public String getDireccion() { return direccion; }
    public double getLatitud() { return latitud; }
    public double getLongitud() { return longitud; }
    public long getCreado() { return creado; }
}
