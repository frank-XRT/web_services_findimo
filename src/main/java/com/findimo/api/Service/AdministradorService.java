package com.findimo.api.Service;

import com.findimo.api.Dto.PaginaAdministracion;

public interface AdministradorService {

    void crearAdministrador(Long idAdministrador, String correo, String contrasena);

    void cambiarContrasena(Long idAdministrador, Long idUsuario, String contrasena, String confirmacion);

    void cambiarEstado(Long idAdministrador, Long idUsuario, Boolean activo);

    PaginaAdministracion consultar(Long idAdministrador, String seccion, int pagina, String buscar);
}
