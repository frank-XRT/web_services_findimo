package com.findimo.api.Service;

import com.findimo.api.Dto.PaginaAdminDto;

public interface AdministradorService {

    void verificarCuenta(Long cuenta);

    void crearAdministrador(Long administrador, String correo, String contrasena, String confirmacion);

    void cambiarContrasena(Long administrador, Long id, String contrasena, String confirmacion);

    void cambiarEstado(Long administrador, String seccion, Long id, Boolean activo);

    PaginaAdminDto consultar(Long administrador, String seccion, int pagina, String buscar);
}
