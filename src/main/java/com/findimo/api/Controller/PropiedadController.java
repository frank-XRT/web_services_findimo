package com.findimo.api.Controller;

import java.util.List;
import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import com.findimo.api.Repository.PerfilArrendadorRepository;
import com.findimo.api.Dto.CatalogosDto;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.findimo.api.Dto.PropiedadRequestDto;
import com.findimo.api.Dto.PropiedadResponseDto;
import com.findimo.api.Service.PropiedadService;

@RestController
@RequestMapping("/api/propiedades")
public class PropiedadController {

	@Autowired
	private PropiedadService propiedadService;

	@Autowired
	private PerfilArrendadorRepository arrendadores;

	@Value("${FINDIMO_GOOGLE_MAPS_KEY:}")
	private String claveGoogleMaps;

	@Value("${FINDIMO_GOOGLE_MAPS_MAP_ID:DEMO_MAP_ID}")
	private String idMapa;

	@GetMapping("/mapa")
	public Map<String, String> configuracionMapa() {
		return Map.of("clave", claveGoogleMaps, "idMapa", idMapa);
	}

	@GetMapping("/catalogos")
	public ResponseEntity<CatalogosDto> obtenerCatalogos() {
		return ResponseEntity.ok()
				.header("Vercel-CDN-Cache-Control", "max-age=3600")
				.body(propiedadService.obtenerCatalogos());
	}

	@PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
	public PropiedadResponseDto crearPropiedad(@RequestBody PropiedadRequestDto dto, HttpServletRequest request) {
		return guardar(dto, List.of(), request);
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public PropiedadResponseDto publicarConFotos(@RequestPart("propiedad") PropiedadRequestDto dto,
			@RequestPart(value = "fotos", required = false) List<MultipartFile> fotos,
			HttpServletRequest request) {
		return guardar(dto, fotos == null ? List.of() : fotos, request);
	}

	private PropiedadResponseDto guardar(PropiedadRequestDto dto, List<MultipartFile> fotos,
			HttpServletRequest request) {
		dto.setIdPerfilArrendador(arrendadorAutenticado(request));
		return propiedadService.crearPropiedad(dto, fotos);
	}

	@PutMapping(path = "/{idPropiedad}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public PropiedadResponseDto actualizar(@PathVariable("idPropiedad") Long idPropiedad,
			@RequestPart("propiedad") PropiedadRequestDto dto,
			@RequestPart(value = "fotos", required = false) List<MultipartFile> fotos,
			HttpServletRequest request) {
		Long idArrendador = arrendadorAutenticado(request);
		return propiedadService.actualizarPropiedad(idPropiedad, idArrendador, dto, fotos == null ? List.of() : fotos);
	}

	@GetMapping("/mis-viviendas")
	public ResponseEntity<List<PropiedadResponseDto>> listarMisViviendas(HttpServletRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(propiedadService.listarDelArrendador(arrendadorAutenticado(request)));
	}

	@PatchMapping("/{idPropiedad}/desactivar")
	public ResponseEntity<Void> desactivar(@PathVariable("idPropiedad") Long idPropiedad, HttpServletRequest request) {
		propiedadService.cambiarEstadoPropio(idPropiedad, arrendadorAutenticado(request), false);
		return ResponseEntity.noContent().build();
	}

	@PatchMapping("/{idPropiedad}/reactivar")
	public ResponseEntity<Void> reactivar(@PathVariable("idPropiedad") Long idPropiedad, HttpServletRequest request) {
		propiedadService.cambiarEstadoPropio(idPropiedad, arrendadorAutenticado(request), true);
		return ResponseEntity.noContent().build();
	}

	private Long arrendadorAutenticado(HttpServletRequest request) {
		var sesion = request.getSession(false);
		if (sesion == null || !(sesion.getAttribute(UsuarioController.USUARIO_EN_SESION) instanceof Long cuenta)) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
		}
		var arrendador = arrendadores.buscarPorUsuario(cuenta)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
		if (!arrendador.getUsuario().isEstado()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN);
		}
		return arrendador.getIdPerfilArrendador();
	}

	@GetMapping
	public ResponseEntity<List<PropiedadResponseDto>> obtenerTodas() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(propiedadService.obtenerTodas());
	}
}
