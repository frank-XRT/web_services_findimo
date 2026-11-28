package com.findimo.api.Service;

import java.nio.file.Path;
import java.util.List;

import org.springframework.web.multipart.MultipartFile;

public interface AlmacenFotosService {

    String RUTA_WEB = "/imagenes/viviendas/";

    Path getDirectorio();

    List<String> guardar(List<MultipartFile> fotos);
}
