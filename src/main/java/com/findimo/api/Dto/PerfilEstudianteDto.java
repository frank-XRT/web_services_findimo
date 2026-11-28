package com.findimo.api.Dto;

import java.util.List;

public class PerfilEstudianteDto {

    private final String nombre;
    private final String universidad;
    private final List<ResenaEstudianteDto> resenas;

    public PerfilEstudianteDto(String nombre, String universidad, List<ResenaEstudianteDto> resenas) {
        this.nombre = nombre;
        this.universidad = universidad;
        this.resenas = resenas;
    }

    public String getNombre() {
        return nombre;
    }

    public String getUniversidad() {
        return universidad;
    }

    public List<ResenaEstudianteDto> getResenas() {
        return resenas;
    }
}
