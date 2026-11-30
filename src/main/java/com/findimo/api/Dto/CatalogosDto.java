package com.findimo.api.Dto;

import java.util.List;

public class CatalogosDto {
    private List<OpcionCatalogoDto> tipos;
    private List<OpcionCatalogoDto> servicios;

    public CatalogosDto(List<OpcionCatalogoDto> tipos, List<OpcionCatalogoDto> servicios) {
        this.tipos = tipos;
        this.servicios = servicios;
    }

    public List<OpcionCatalogoDto> getTipos() {
        return tipos;
    }

    public List<OpcionCatalogoDto> getServicios() {
        return servicios;
    }
}
