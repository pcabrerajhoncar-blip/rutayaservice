package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla calificaciones: una por usuario y ruta (si vuelve a calificar, se actualiza). */
@Entity
@Table(name = "calificaciones")
public class Calificacion {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "usuario_id", nullable = false, length = 36)
    private String usuarioId;

    @Column(name = "ruta_id", nullable = false)
    private Integer rutaId;

    @Column(name = "estrellas", nullable = false)
    private short estrellas;

    @Column(name = "comentario", length = 300)
    private String comentario;

    @Column(name = "creado", nullable = false)
    @Convert(converter = MillisAFecha.class)
    private long creado;

    @Column(name = "actualizado", nullable = false)
    @Convert(converter = MillisAFecha.class)
    private long actualizado;

    protected Calificacion() {
    }

    public Calificacion(String id, String usuarioId, Integer rutaId, short estrellas, String comentario, long ahora) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.rutaId = rutaId;
        this.estrellas = estrellas;
        this.comentario = comentario;
        this.creado = ahora;
        this.actualizado = ahora;
    }

    public void actualizar(short estrellas, String comentario, long ahora) {
        this.estrellas = estrellas;
        this.comentario = comentario;
        this.actualizado = ahora;
    }

    public String getId() { return id; }
    public String getUsuarioId() { return usuarioId; }
    public Integer getRutaId() { return rutaId; }
    public short getEstrellas() { return estrellas; }
    public String getComentario() { return comentario; }
    public long getActualizado() { return actualizado; }
}
