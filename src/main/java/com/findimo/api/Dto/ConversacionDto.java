package com.findimo.api.Dto;

import java.time.Instant;

public class ConversacionDto {

    private final Long idSolicitud;
    private final Long idPropiedad;
    private final String vivienda;
    private final String distrito;
    private final String contacto;
    private final String situacion;
    private final boolean arrendador;
    private final String reserva;
    private final Instant reservaFinalizadaEn;
    private final boolean resenaRegistrada;
    private final boolean resenaViviendaRegistrada;
    private final boolean reservaSolicitadaPorMi;

    public ConversacionDto(Long idSolicitud, Long idPropiedad, String vivienda, String distrito, String contacto,
            String situacion, boolean arrendador, String reserva, Instant reservaFinalizadaEn,
            boolean resenaRegistrada, boolean resenaViviendaRegistrada,
            boolean reservaSolicitadaPorMi) {
        this.idSolicitud = idSolicitud;
        this.idPropiedad = idPropiedad;
        this.vivienda = vivienda;
        this.distrito = distrito;
        this.contacto = contacto;
        this.situacion = situacion;
        this.arrendador = arrendador;
        this.reserva = reserva;
        this.reservaFinalizadaEn = reservaFinalizadaEn;
        this.resenaRegistrada = resenaRegistrada;
        this.resenaViviendaRegistrada = resenaViviendaRegistrada;
        this.reservaSolicitadaPorMi = reservaSolicitadaPorMi;
    }

    public Long getIdSolicitud() {
        return idSolicitud;
    }

    public Long getIdPropiedad() {
        return idPropiedad;
    }

    public String getVivienda() {
        return vivienda;
    }

    public String getDistrito() {
        return distrito;
    }

    public String getContacto() {
        return contacto;
    }

    public String getSituacion() {
        return situacion;
    }

    public boolean isArrendador() {
        return arrendador;
    }

    public String getReserva() {
        return reserva;
    }

    public Instant getReservaFinalizadaEn() {
        return reservaFinalizadaEn;
    }

    public boolean isResenaRegistrada() {
        return resenaRegistrada;
    }

    public boolean isResenaViviendaRegistrada() {
        return resenaViviendaRegistrada;
    }

    public boolean isReservaSolicitadaPorMi() {
        return reservaSolicitadaPorMi;
    }
}
