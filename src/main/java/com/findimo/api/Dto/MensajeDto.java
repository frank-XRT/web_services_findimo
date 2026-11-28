package com.findimo.api.Dto;

import java.time.Instant;

public class MensajeDto {

    private final Long idMensaje;
    private final boolean propio;
    private final String texto;
    private final Instant fecha;

    public MensajeDto(Long idMensaje, boolean propio, String texto, Instant fecha) {
        this.idMensaje = idMensaje;
        this.propio = propio;
        this.texto = texto;
        this.fecha = fecha;
    }

    public Long getIdMensaje() {
        return idMensaje;
    }

    public boolean isPropio() {
        return propio;
    }

    public String getTexto() {
        return texto;
    }

    public Instant getFecha() {
        return fecha;
    }
}
