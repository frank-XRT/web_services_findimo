package com.findimo.api.Service.Impl;

import java.util.Optional;
import java.util.UUID;

import com.findimo.api.Dto.FotoDto;
import com.findimo.api.Entity.FotoEntity;
import com.findimo.api.Repository.FotoRepository;
import com.findimo.api.Service.FotosBaseDatosService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FotosBaseDatosServiceImpl implements FotosBaseDatosService {
    private final FotoRepository fotoRepository;

    public FotosBaseDatosServiceImpl(FotoRepository fotoRepository) {
        this.fotoRepository = fotoRepository;
    }

    @Override
    @Transactional
    public String guardar(String formato, byte[] contenido) {
        UUID id = UUID.randomUUID();
        String tipo = "image/" + formato;
        fotoRepository.guardar(id, tipo, contenido);
        return RUTA + id;
    }

    @Override
    public Optional<FotoDto> obtener(UUID id) {
        String ruta = RUTA + id;
        FotoEntity foto = fotoRepository.buscarPublicada(id, ruta).orElse(null);
        if (foto == null) {
            return Optional.empty();
        }
        return Optional.of(new FotoDto(foto.getTipo(), foto.getContenido()));
    }
}
