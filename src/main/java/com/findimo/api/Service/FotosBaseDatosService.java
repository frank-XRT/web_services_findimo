package com.findimo.api.Service;

import java.util.Optional;
import java.util.UUID;

import com.findimo.api.Dto.FotoDto;

public interface FotosBaseDatosService {

    String RUTA = "/imagenes/viviendas-db/";

    String guardar(String formato, byte[] contenido);

    Optional<FotoDto> obtener(UUID id);
}
