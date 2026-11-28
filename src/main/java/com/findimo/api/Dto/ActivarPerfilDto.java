package com.findimo.api.Dto;

import java.math.BigDecimal;

public class ActivarPerfilDto {

    private Tipo tipo;
    private String nombreUniversidad;
    private BigDecimal presupuestoMaximo;
    private String cuentaBancaria;

    public ActivarPerfilDto() {
    }

    public ActivarPerfilDto(Tipo tipo, String nombreUniversidad, BigDecimal presupuestoMaximo, String cuentaBancaria) {
        this.tipo = tipo;
        this.nombreUniversidad = nombreUniversidad;
        this.presupuestoMaximo = presupuestoMaximo;
        this.cuentaBancaria = cuentaBancaria;
    }

    public Tipo getTipo() {
        return tipo;
    }

    public void setTipo(Tipo tipo) {
        this.tipo = tipo;
    }

    public String getNombreUniversidad() {
        return nombreUniversidad;
    }

    public void setNombreUniversidad(String nombreUniversidad) {
        this.nombreUniversidad = nombreUniversidad;
    }

    public BigDecimal getPresupuestoMaximo() {
        return presupuestoMaximo;
    }

    public void setPresupuestoMaximo(BigDecimal presupuestoMaximo) {
        this.presupuestoMaximo = presupuestoMaximo;
    }

    public String getCuentaBancaria() {
        return cuentaBancaria;
    }

    public void setCuentaBancaria(String cuentaBancaria) {
        this.cuentaBancaria = cuentaBancaria;
    }

    public enum Tipo { ESTUDIANTE, ARRENDADOR }
}
