package com.findimo.api.Dto;

import java.util.List;

public class ResenasPerfilDto {

    private List<ResenaResponseDto> recibidas;
    private List<ResenaResponseDto> escritas;

    public ResenasPerfilDto() {
    }

    public ResenasPerfilDto(List<ResenaResponseDto> recibidas, List<ResenaResponseDto> escritas) {
        this.recibidas = recibidas;
        this.escritas = escritas;
    }

    public List<ResenaResponseDto> getRecibidas() {
        return recibidas;
    }

    public void setRecibidas(List<ResenaResponseDto> recibidas) {
        this.recibidas = recibidas;
    }

    public List<ResenaResponseDto> getEscritas() {
        return escritas;
    }

    public void setEscritas(List<ResenaResponseDto> escritas) {
        this.escritas = escritas;
    }
}
