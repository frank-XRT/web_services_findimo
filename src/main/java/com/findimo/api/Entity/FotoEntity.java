package com.findimo.api.Entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tt_foto_binaria", schema = "findimo")
public class FotoEntity {
    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "tipo", nullable = false, length = 20)
    private String tipo;

    @Column(name = "contenido", nullable = false, columnDefinition = "bytea")
    private byte[] contenido;

    public String getTipo() {
        return tipo;
    }

    public byte[] getContenido() {
        return contenido;
    }
}
