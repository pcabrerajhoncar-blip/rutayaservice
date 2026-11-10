package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla usuarios: cuentas (opcionales) de la app. La contraseña solo se guarda como hash. */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "correo", nullable = false, length = 120, unique = true)
    private String correo;

    @Column(name = "nombre", nullable = false, length = 80)
    private String nombre;

    @Column(name = "clave_hash", nullable = false, length = 200)
    private String claveHash;

    @Column(name = "creado", nullable = false)
    @Convert(converter = MillisAFecha.class)
    private long creado;

    protected Usuario() {
    }

    public Usuario(String id, String correo, String nombre, String claveHash, long creado) {
        this.id = id;
        this.correo = correo;
        this.nombre = nombre;
        this.claveHash = claveHash;
        this.creado = creado;
    }

    public String getId() { return id; }
    public String getCorreo() { return correo; }
    public String getNombre() { return nombre; }
    public String getClaveHash() { return claveHash; }
    public long getCreado() { return creado; }

    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setClaveHash(String claveHash) { this.claveHash = claveHash; }
}
