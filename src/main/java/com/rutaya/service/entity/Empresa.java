package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla empresas: empresa o asociación que opera una o varias rutas. */
@Entity
@Table(name = "empresas")
public class Empresa {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Column(name = "telefono", length = 20)
    private String telefono;

    @Column(name = "descripcion", length = 255)
    private String descripcion;

    protected Empresa() {
    }

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public String getTelefono() { return telefono; }
    public String getDescripcion() { return descripcion; }
}
