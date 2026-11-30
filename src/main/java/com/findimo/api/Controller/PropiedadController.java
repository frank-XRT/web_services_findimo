package com.findimo.api.Controller;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.findimo.api.Dto.CatalogosDto;
import com.findimo.api.Dto.PropiedadRequestDto;
import com.findimo.api.Dto.PropiedadResponseDto;
import com.findimo.api.Entity.PerfilArrendadorEntity;
import com.findimo.api.Repository.PerfilArrendadorRepository;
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

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PropiedadResponseDto publicarConFotos(
            @RequestPart("propiedad") PropiedadRequestDto dto,
            @RequestPart(value = "fotos", required = false) List<MultipartFile> fotos,
            HttpServletRequest peticion) {

        dto.setIdPerfilArrendador(arrendadorAutenticado(peticion));

        if (fotos == null) {
            fotos = List.of();
        }

        return propiedadService.crearPropiedad(dto, fotos);
    }

    @PutMapping(path = "/{idPropiedad}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PropiedadResponseDto actualizar(
            @PathVariable("idPropiedad") Long idPropiedad,
            @RequestPart("propiedad") PropiedadRequestDto dto,
            @RequestPart(value = "fotos", required = false) List<MultipartFile> fotos,
            HttpServletRequest peticion) {

        Long idArrendador = arrendadorAutenticado(peticion);

        if (fotos == null) {
            fotos = List.of();
        }

        return propiedadService.actualizarPropiedad(idPropiedad, idArrendador, dto, fotos);
    }

    @GetMapping("/mis-viviendas")
    public ResponseEntity<List<PropiedadResponseDto>> listarMisViviendas(HttpServletRequest peticion) {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(propiedadService.listarDelArrendador(arrendadorAutenticado(peticion)));
    }

    @PatchMapping("/{idPropiedad}/desactivar")
    public ResponseEntity<Void> desactivar(
            @PathVariable("idPropiedad") Long idPropiedad,
            HttpServletRequest peticion) {

        propiedadService.cambiarEstadoPropio(idPropiedad, arrendadorAutenticado(peticion), false);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{idPropiedad}/reactivar")
    public ResponseEntity<Void> reactivar(
            @PathVariable("idPropiedad") Long idPropiedad,
            HttpServletRequest peticion) {

        propiedadService.cambiarEstadoPropio(idPropiedad, arrendadorAutenticado(peticion), true);

        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<PropiedadResponseDto>> obtenerTodas() {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(propiedadService.obtenerTodas());
    }

    private Long arrendadorAutenticado(HttpServletRequest peticion) {

        HttpSession sesion = peticion.getSession(false);

        if (sesion == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        Object cuentaEnSesion = sesion.getAttribute(UsuarioController.USUARIO_EN_SESION);

        if (!(cuentaEnSesion instanceof Long)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        Long cuenta = (Long) cuentaEnSesion;

        Optional<PerfilArrendadorEntity> perfilEncontrado = arrendadores.buscarPorUsuario(cuenta);

        if (perfilEncontrado.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        PerfilArrendadorEntity arrendador = perfilEncontrado.get();

        if (!arrendador.getUsuario().isEstado()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        return arrendador.getIdPerfilArrendador();
    }
}
