package com.findimo.api.Service;

import java.util.List;
import org.springframework.web.multipart.MultipartFile;

import com.findimo.api.Dto.PropiedadRequestDto;
import com.findimo.api.Dto.CatalogosDto;
import com.findimo.api.Dto.PropiedadResponseDto;

public interface PropiedadService {

	CatalogosDto obtenerCatalogos();

	PropiedadResponseDto crearPropiedad(PropiedadRequestDto request, List<MultipartFile> fotos);

	PropiedadResponseDto actualizarPropiedad(Long idPropiedad, Long idArrendador, PropiedadRequestDto request, List<MultipartFile> fotos);

	List<PropiedadResponseDto> obtenerTodas();

	List<PropiedadResponseDto> listarDelArrendador(Long idArrendador);

	void cambiarEstadoPropio(Long idPropiedad, Long idArrendador, boolean activo);
}
