package com.findimo.api.Dto;

public class FotoDto {
    private final String tipo;
    private final byte[] contenido;

    public FotoDto(String tipo, byte[] contenido) {
        this.tipo = tipo;
        this.contenido = contenido;
    }

    public String getTipo() {
        return tipo;
    }

    public byte[] getContenido() {
        return contenido;
    }
}
