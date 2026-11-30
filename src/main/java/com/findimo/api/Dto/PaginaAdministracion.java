package com.findimo.api.Dto;

import java.util.List;
import java.util.Map;

public class PaginaAdministracion {

    private List<Map<String, Object>> filas;
    private boolean haySiguiente;

    public PaginaAdministracion(List<Map<String, Object>> filas, boolean haySiguiente) {
        this.filas = filas;
        this.haySiguiente = haySiguiente;
    }

    public List<Map<String, Object>> getFilas() {
        return filas;
    }

    public boolean getHaySiguiente() {
        return haySiguiente;
    }
}
