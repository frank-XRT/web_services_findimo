package com.findimo.api.Entity;

import java.time.LocalDateTime;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "tt_solicitud_alquiler", schema = "findimo")
public class SolicitudAlquilerEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IDSOLICITUDALQUILER")
    private Long idSolicitudAlquiler;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "IDPERFILESTUDIANTE", nullable = false)
    private PerfilEstudianteEntity perfilEstudiante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "IDPROPIEDAD", nullable = false)
    private PropiedadEntity propiedad;

    @Column(name = "ESTADO", nullable = false)
    private String estado = "PENDIENTE";

    @Column(name = "FECHACREACION", insertable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "reserva_iniciada_por_arrendador", nullable = false)
    private boolean reservaIniciadaPorArrendador;

    @Column(name = "reserva_finalizada_en")
    private Instant reservaFinalizadaEn;

    public SolicitudAlquilerEntity() {
    }

    public Long getIdSolicitudAlquiler() {
        return idSolicitudAlquiler;
    }

    public void setIdSolicitudAlquiler(Long idSolicitudAlquiler) {
        this.idSolicitudAlquiler = idSolicitudAlquiler;
    }

    public PerfilEstudianteEntity getPerfilEstudiante() {
        return perfilEstudiante;
    }

    public void setPerfilEstudiante(PerfilEstudianteEntity perfilEstudiante) {
        this.perfilEstudiante = perfilEstudiante;
    }

    public PropiedadEntity getPropiedad() {
        return propiedad;
    }

    public void setPropiedad(PropiedadEntity propiedad) {
        this.propiedad = propiedad;
    }

    public String getSituacion() {
        return switch (estado) {
            case "ACEPTADA", "CONFIRMADA", "FINALIZADA" -> "ACEPTADA";
            case "CANCELADA" -> "CANCELADA";
            default -> "PENDIENTE";
        };
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public boolean isReservaIniciadaPorArrendador() {
        return reservaIniciadaPorArrendador;
    }

    public Instant getReservaFinalizadaEn() {
        return reservaFinalizadaEn;
    }

    public String getReserva() {
        return switch (estado) {
            case "RESERVA_PENDIENTE" -> "PENDIENTE";
            case "CONFIRMADA", "RECHAZADA", "FINALIZADA" -> estado;
            default -> null;
        };
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public void iniciarReserva(boolean arrendador) {
        estado = "RESERVA_PENDIENTE";
        reservaIniciadaPorArrendador = arrendador;
    }

    public void finalizarReserva() {
        estado = "FINALIZADA";
        reservaFinalizadaEn = Instant.now();
    }

}