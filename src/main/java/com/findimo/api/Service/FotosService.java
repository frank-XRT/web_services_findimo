package com.findimo.api.Service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

public interface FotosService {
    List<String> guardar(List<MultipartFile> fotos);
}
