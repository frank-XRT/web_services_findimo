package com.findimo.api.Dto;

import java.time.LocalDateTime;

public class ResenaEstudianteDto {

    private final Long id;
    private final Integer calificacion;
    private final String comentario;
    private final LocalDateTime fecha;

    public ResenaEstudianteDto(Long id, Integer calificacion, String comentario, LocalDateTime fecha) {
        this.id = id;
        this.calificacion = calificacion;
        this.comentario = comentario;
        this.fecha = fecha;
    }

    public Long getId() {
        return id;
    }

    public Integer getCalificacion() {
        return calificacion;
    }

    public String getComentario() {
        return comentario;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }
}
