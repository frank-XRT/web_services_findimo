package com.findimo.api.Dto;

public class NuevaResenaDto {

    private Integer calificacion;
    private String comentario;

    public NuevaResenaDto() {
    }

    public Integer getCalificacion() {
        return calificacion;
    }

    public void setCalificacion(Integer calificacion) {
        this.calificacion = calificacion;
    }

    public String getComentario() {
        return comentario;
    }

    public void setComentario(String comentario) {
        this.comentario = comentario;
    }
}
