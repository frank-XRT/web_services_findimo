package com.findimo.api.Controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.findimo.api.Dto.SolicitudAlquilerRequestDto;
import com.findimo.api.Dto.SolicitudAlquilerResponseDto;
import com.findimo.api.Repository.PerfilEstudianteRepository;
import com.findimo.api.Service.SolicitudAlquilerService;

@RestController
@RequestMapping("/api/solicitudes-alquiler")
public class SolicitudAlquilerController {

    @Autowired
    private SolicitudAlquilerService solicitudAlquilerService;

    @Autowired
    private PerfilEstudianteRepository perfiles;

    @PostMapping
    public SolicitudAlquilerResponseDto registrarSolicitud(
            @RequestBody SolicitudAlquilerRequestDto dto,
            HttpServletRequest peticion) {

        HttpSession sesion = peticion.getSession(false);

        if (sesion == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        Object cuentaEnSesion = sesion.getAttribute(UsuarioController.USUARIO_EN_SESION);

        if (!(cuentaEnSesion instanceof Long)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        Long cuenta = (Long) cuentaEnSesion;

        if (dto.getIdPerfilEstudiante() == null || dto.getIdPropiedad() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        if (!perfiles.perteneceAlUsuario(dto.getIdPerfilEstudiante(), cuenta)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        return solicitudAlquilerService.registrarSolicitud(dto);
    }
}
