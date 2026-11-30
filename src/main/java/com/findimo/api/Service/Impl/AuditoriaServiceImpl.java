package com.findimo.api.Service.Impl;

import com.findimo.api.Dto.AuditoriaRequestDto;
import com.findimo.api.Entity.AuditoriaEntity;
import com.findimo.api.Repository.AuditoriaRepository;
import com.findimo.api.Service.AuditoriaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AuditoriaServiceImpl implements AuditoriaService {

    @Autowired
    private AuditoriaRepository auditoriaRepository;

    @Override
    public void registrarAuditoria(AuditoriaRequestDto dto) {

        AuditoriaEntity auditoria = new AuditoriaEntity();

        auditoria.setIdUsuarioEditar(dto.getIdUsuarioEditar());
        auditoria.setDatosAnteriores(dto.getDatosAnteriores());
        auditoria.setDatosNuevos(dto.getDatosNuevos());
        auditoria.setEstado(dto.getEstado() == null || dto.getEstado());

        auditoriaRepository.save(auditoria);
    }
}
