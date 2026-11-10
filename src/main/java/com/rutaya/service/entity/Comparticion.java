package com.rutaya.service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla comparticiones: un viaje que se comparte por enlace. La ubicación se borra al terminar. */
@Entity
@Table(name = "comparticiones")
public class Comparticion {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "token", nullable = false, length = 40, unique = true)
    private String token;

    @Column(name = "usuario_id", nullable = false, length = 36)
    private String usuarioId;

    @Column(name = "nombre", nullable = false, length = 80)
    private String nombre;

    @Column(name = "ruta_nombre", length = 120)
    private String rutaNombre;

    @Column(name = "destino", length = 200)
    private String destino;

    @Column(name = "latitud")
    private Double latitud;

    @Column(name = "longitud")
    private Double longitud;

    @Column(name = "actualizado", nullable = false)
    @Convert(converter = MillisAFecha.class)
    private long actualizado;

    @Column(name = "activo", nullable = false)
    private boolean activo;

    @Column(name = "sos", nullable = false)
    private boolean sos;

    @Column(name = "creado", nullable = false)
    @Convert(converter = MillisAFecha.class)
    private long creado;

    protected Comparticion() {
    }

    public Comparticion(String id, String token, String usuarioId, String nombre, String rutaNombre,
                        String destino, Double latitud, Double longitud, long ahora) {
        this.id = id;
        this.token = token;
        this.usuarioId = usuarioId;
        this.nombre = nombre;
        this.rutaNombre = rutaNombre;
        this.destino = destino;
        this.latitud = latitud;
        this.longitud = longitud;
        this.actualizado = ahora;
        this.creado = ahora;
        this.activo = true;
        this.sos = false;
    }

    /** Guarda la última ubicación conocida. */
    public void actualizar(double lat, double lng, boolean sos, long ahora) {
        this.latitud = lat;
        this.longitud = lng;
        this.sos = this.sos || sos;
        this.actualizado = ahora;
    }

    /** Termina de compartir y borra la ubicación guardada. */
    public void terminar(long ahora) {
        this.activo = false;
        this.latitud = null;
        this.longitud = null;
        this.actualizado = ahora;
    }

    public String getId() { return id; }
    public String getToken() { return token; }
    public String getUsuarioId() { return usuarioId; }
    public String getNombre() { return nombre; }
    public String getRutaNombre() { return rutaNombre; }
    public String getDestino() { return destino; }
    public Double getLatitud() { return latitud; }
    public Double getLongitud() { return longitud; }
    public long getActualizado() { return actualizado; }
    public boolean isActivo() { return activo; }
    public boolean isSos() { return sos; }
    public long getCreado() { return creado; }
}
