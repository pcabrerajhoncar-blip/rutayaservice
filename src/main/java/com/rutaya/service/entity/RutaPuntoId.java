package com.rutaya.service.entity;

import java.io.Serializable;
import java.util.Objects;

/** Llave compuesta (ruta_id, orden) de la tabla ruta_puntos. */
public class RutaPuntoId implements Serializable {

    private Integer rutaId;
    private Integer orden;

    public RutaPuntoId() {
    }

    public RutaPuntoId(Integer rutaId, Integer orden) {
        this.rutaId = rutaId;
        this.orden = orden;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RutaPuntoId that)) return false;
        return Objects.equals(rutaId, that.rutaId) && Objects.equals(orden, that.orden);
    }

    @Override
    public int hashCode() {
        return Objects.hash(rutaId, orden);
    }
}
