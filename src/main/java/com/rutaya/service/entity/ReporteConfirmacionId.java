package com.rutaya.service.entity;

import java.io.Serializable;
import java.util.Objects;

/** Llave compuesta (reporte_id, usuario_id) de reporte_confirmaciones. */
public class ReporteConfirmacionId implements Serializable {

    private String reporteId;
    private String usuarioId;

    public ReporteConfirmacionId() {
    }

    public ReporteConfirmacionId(String reporteId, String usuarioId) {
        this.reporteId = reporteId;
        this.usuarioId = usuarioId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ReporteConfirmacionId that)) return false;
        return Objects.equals(reporteId, that.reporteId) && Objects.equals(usuarioId, that.usuarioId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(reporteId, usuarioId);
    }
}
