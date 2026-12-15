package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

/** Tabla reporte_confirmaciones: "yo también lo vi" (una por persona y reporte). */
@Entity
@Table(name = "reporte_confirmaciones")
@IdClass(ReporteConfirmacionId.class)
public class ReporteConfirmacion {

    @Id
    @Column(name = "reporte_id", length = 36)
    private String reporteId;

    @Id
    @Column(name = "usuario_id", length = 36)
    private String usuarioId;

    @Column(name = "creado", nullable = false)
    @Convert(converter = MillisAFecha.class)
    private long creado;

    protected ReporteConfirmacion() {
    }

    public ReporteConfirmacion(String reporteId, String usuarioId, long creado) {
        this.reporteId = reporteId;
        this.usuarioId = usuarioId;
        this.creado = creado;
    }

    public String getReporteId() { return reporteId; }
    public String getUsuarioId() { return usuarioId; }
}
