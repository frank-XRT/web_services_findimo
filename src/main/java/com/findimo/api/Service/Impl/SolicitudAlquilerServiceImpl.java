package com.findimo.api.Service.Impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.findimo.api.Dto.SolicitudAlquilerRequestDto;
import com.findimo.api.Dto.SolicitudAlquilerResponseDto;
import com.findimo.api.Entity.PerfilArrendadorEntity;
import com.findimo.api.Entity.PerfilEstudianteEntity;
import com.findimo.api.Entity.PropiedadEntity;
import com.findimo.api.Entity.SolicitudAlquilerEntity;
import com.findimo.api.Entity.UsuarioEntity;
import com.findimo.api.Repository.PerfilEstudianteRepository;
import com.findimo.api.Repository.PropiedadRepository;
import com.findimo.api.Repository.SolicitudAlquilerRepository;
import com.findimo.api.Service.SolicitudAlquilerService;

@Service
public class SolicitudAlquilerServiceImpl implements SolicitudAlquilerService {

    @Autowired
    private SolicitudAlquilerRepository solicitudAlquilerRepository;

    @Autowired
    private PerfilEstudianteRepository perfilEstudianteRepository;

    @Autowired
    private PropiedadRepository propiedadRepository;

    @Override
    @Transactional
    public SolicitudAlquilerResponseDto registrarSolicitud(SolicitudAlquilerRequestDto dto) {

        Long idPerfilEstudiante = dto.getIdPerfilEstudiante();
        Long idPropiedad = dto.getIdPropiedad();

        PerfilEstudianteEntity perfilEstudiante = perfilEstudianteRepository
                .bloquearPorId(idPerfilEstudiante).orElse(null);
        if (perfilEstudiante == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        PropiedadEntity propiedad = propiedadRepository.bloquearPorId(idPropiedad).orElse(null);
        if (propiedad == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        PerfilArrendadorEntity perfilArrendador = propiedad.getPerfilArrendador();
        UsuarioEntity arrendador = null;
        if (perfilArrendador != null) {
            arrendador = perfilArrendador.getUsuario();
        }

        if (arrendador != null) {
            Long idArrendador = arrendador.getIdUsuario();
            Long idEstudiante = perfilEstudiante.getUsuario().getIdUsuario();
            if (idArrendador.equals(idEstudiante)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes solicitar una vivienda propia.");
            }
        }

        List<SolicitudAlquilerEntity> solicitudes = solicitudAlquilerRepository.buscarSolicitudesVigentes(
                idPerfilEstudiante, idPropiedad);
        if (!solicitudes.isEmpty()) {
            SolicitudAlquilerEntity solicitudExistente = solicitudes.get(0);
            return convertir(solicitudExistente);
        }

        if (arrendador == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La vivienda no tiene un arrendador asociado.");
        }

        if (!Boolean.TRUE.equals(propiedad.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La vivienda no está disponible.");
        }

        boolean reservada = solicitudAlquilerRepository
                .existeReserva(idPropiedad, "CONFIRMADA");
        if (reservada) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La vivienda no está disponible.");
        }

        SolicitudAlquilerEntity solicitud = new SolicitudAlquilerEntity();
        solicitud.setPerfilEstudiante(perfilEstudiante);
        solicitud.setPropiedad(propiedad);

        SolicitudAlquilerEntity solicitudGuardada = solicitudAlquilerRepository.save(solicitud);
        return convertir(solicitudGuardada);
    }

    private SolicitudAlquilerResponseDto convertir(SolicitudAlquilerEntity solicitud) {
        Long idPerfilEstudiante = solicitud.getPerfilEstudiante().getIdPerfilEstudiante();
        Long idPropiedad = solicitud.getPropiedad().getIdPropiedad();
        boolean activa = !"CANCELADA".equals(solicitud.getSituacion());

        SolicitudAlquilerResponseDto respuesta = new SolicitudAlquilerResponseDto();
        respuesta.setIdSolicitudAlquiler(solicitud.getIdSolicitudAlquiler());
        respuesta.setIdPerfilEstudiante(idPerfilEstudiante);
        respuesta.setIdPropiedad(idPropiedad);
        respuesta.setEstado(activa);
        respuesta.setFechaCreacion(solicitud.getFechaCreacion());
        return respuesta;
    }
}
