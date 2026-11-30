package com.findimo.api.Controller;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.findimo.api.Entity.FotoEntity;
import com.findimo.api.Repository.FotoRepository;

@RestController
@Profile("cloud")
public class FotosController {

    @Autowired
    private FotoRepository fotoRepository;

    private static final String RUTA_FOTOS_ANTIGUAS = "/imagenes/viviendas-db/";

    @GetMapping(RUTA_FOTOS_ANTIGUAS + "{id}")
    public ResponseEntity<byte[]> obtener(@PathVariable UUID id) {

        FotoEntity foto = fotoRepository.buscarPublicada(id, RUTA_FOTOS_ANTIGUAS + id).orElse(null);

        if (foto == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.getTipo()))
                .body(foto.getContenido());
    }
}
