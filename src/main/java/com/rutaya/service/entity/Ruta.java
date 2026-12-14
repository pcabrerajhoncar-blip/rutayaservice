package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** Tabla rutas: una ruta de transporte en un sentido (ej.: "Línea Morada B – Ida"). */
@Entity
@Table(name = "rutas")
public class Ruta {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Column(name = "tipo_transporte", nullable = false, length = 40)
    private String tipoTransporte;

    @Column(name = "descripcion", length = 255)
    private String descripcion;

    @Column(name = "es_circular", nullable = false)
    private boolean esCircular;

    @Column(name = "minutos_vuelta")
    private Integer minutosVuelta;

    @Column(name = "frecuencia_min")
    private Integer frecuenciaMin;

    /** Pasaje entero. */
    @Column(name = "precio", precision = 6, scale = 2)
    private BigDecimal precio;

    /** Medio pasaje (universitario / escolar). */
    @Column(name = "precio_medio", precision = 6, scale = 2)
    private BigDecimal precioMedio;

    /**
     * Primera y última salida del día (columnas TIME). Se leen como texto "HH:mm:ss" a propósito: así la zona
     * horaria del servidor (UTC en Render) no las desplaza.
     */
    @Column(name = "hora_inicio")
    private String horaInicio;

    @Column(name = "hora_fin")
    private String horaFin;

    /** Color de la línea en el mapa (#RRGGBB). */
    @Column(name = "color", length = 7)
    private String color;

    /** NORMAL = frecuencia fija; LLENA_Y_SALE = la combi sale cuando se llena. */
    @Column(name = "modalidad", nullable = false, length = 20)
    private String modalidad = "NORMAL";

    @Column(name = "empresa_id")
    private Integer empresaId;

    protected Ruta() {
    }

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public String getTipoTransporte() { return tipoTransporte; }
    public String getDescripcion() { return descripcion; }
    public boolean isEsCircular() { return esCircular; }
    public Integer getMinutosVuelta() { return minutosVuelta; }
    public Integer getFrecuenciaMin() { return frecuenciaMin; }
    public BigDecimal getPrecio() { return precio; }
    public BigDecimal getPrecioMedio() { return precioMedio; }
    public String getHoraInicio() { return horaInicio; }
    public String getHoraFin() { return horaFin; }
    public String getColor() { return color; }
    public String getModalidad() { return modalidad; }
    public Integer getEmpresaId() { return empresaId; }
}
