package com.findimo.api.Dto;

public class OpcionCatalogoDto {
    private final Integer id;
    private final String nombre;

    public OpcionCatalogoDto(Integer id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }

    public Integer getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }
}
