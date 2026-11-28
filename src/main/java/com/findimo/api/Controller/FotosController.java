package com.findimo.api.Controller;

import java.util.UUID;

import com.findimo.api.Dto.FotoDto;
import com.findimo.api.Service.FotosBaseDatosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("cloud")
public class FotosController {
    @Autowired
    private FotosBaseDatosService fotos;

    @GetMapping(FotosBaseDatosService.RUTA + "{id}")
    public ResponseEntity<byte[]> obtener(@PathVariable UUID id) {
        FotoDto foto = fotos.obtener(id).orElse(null);
        if (foto == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.getTipo()))
                .body(foto.getContenido());
    }
}
