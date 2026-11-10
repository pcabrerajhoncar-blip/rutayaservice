package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla contactos: personas de confianza a quienes se envía el enlace de seguimiento. */
@Entity
@Table(name = "contactos")
public class Contacto {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "usuario_id", nullable = false, length = 36)
    private String usuarioId;

    @Column(name = "nombre", nullable = false, length = 80)
    private String nombre;

    @Column(name = "telefono", nullable = false, length = 20)
    private String telefono;

    @Column(name = "creado", nullable = false)
    @Convert(converter = MillisAFecha.class)
    private long creado;

    protected Contacto() {
    }

    public Contacto(String id, String usuarioId, String nombre, String telefono, long creado) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.nombre = nombre;
        this.telefono = telefono;
        this.creado = creado;
    }

    public String getId() { return id; }
    public String getUsuarioId() { return usuarioId; }
    public String getNombre() { return nombre; }
    public String getTelefono() { return telefono; }
    public long getCreado() { return creado; }
}
