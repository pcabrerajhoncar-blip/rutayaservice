package com.rutaya.service.entity;

import java.io.Serializable;
import java.util.Objects;

/** Llave compuesta (ruta_id, orden) de la tabla ruta_paraderos. */
public class RutaParaderoId implements Serializable {

    private Integer rutaId;
    private Integer orden;

    public RutaParaderoId() {
    }

    public RutaParaderoId(Integer rutaId, Integer orden) {
        this.rutaId = rutaId;
        this.orden = orden;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RutaParaderoId that)) return false;
        return Objects.equals(rutaId, that.rutaId) && Objects.equals(orden, that.orden);
    }

    @Override
    public int hashCode() {
        return Objects.hash(rutaId, orden);
    }
}
