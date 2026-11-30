package com.findimo.api.Service.Impl;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.findimo.api.Dto.PaginaAdministracion;
import com.findimo.api.Entity.AuditoriaEntity;
import com.findimo.api.Entity.RolEntity;
import com.findimo.api.Entity.UsuarioEntity;
import com.findimo.api.Repository.AdministradorRepository;
import com.findimo.api.Repository.AuditoriaRepository;
import com.findimo.api.Repository.RolRepository;
import com.findimo.api.Repository.UsuarioRepository;
import com.findimo.api.Service.AdministradorService;
import com.findimo.api.Service.UsuarioService;

@Service
public class AdministradorServiceImpl implements AdministradorService {

    private static final String ROL_ADMINISTRADOR = "ADMINISTRADOR";
    private static final int TAMANO_PAGINA = 25;

    @Autowired
    private AdministradorRepository administradorRepository;

    @Autowired
    private AuditoriaRepository auditoriaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private RolRepository rolRepository;

    private Pbkdf2PasswordEncoder codificadorContrasenas =
            Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();

    private void verificarCuenta(Long idAdministrador) {
        if (idAdministrador == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        UsuarioEntity usuario = usuarioRepository.findById(idAdministrador).orElse(null);
        if (usuario == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (!usuario.isEstado()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (!ROL_ADMINISTRADOR.equals(usuario.getRol().getNombreRol())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    @Override
    @Transactional
    public void crearAdministrador(Long idAdministrador, String correo, String contrasena) {
        RolEntity rolAdministrador = rolRepository.bloquearPorNombre(ROL_ADMINISTRADOR);
        verificarCuenta(idAdministrador);
        if (correo == null || !correo.contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El correo debe contener un @.");
        }
        String correoCuenta = correo.strip();
        validarContrasena(contrasena);
        usuarioService.reservarCorreoDisponible(correoCuenta);

        String contrasenaCodificada = "{pbkdf2@SpringSecurity_v5_8}" + codificadorContrasenas.encode(contrasena);
        UsuarioEntity usuario = new UsuarioEntity();
        usuario.setCorreoElectronico(correoCuenta);
        usuario.setContrasena(contrasenaCodificada);
        int posicionArroba = correoCuenta.indexOf('@');
        if (posicionArroba == 0) {
            usuario.setNombre("Administrador");
        } else {
            usuario.setNombre(correoCuenta.substring(0, posicionArroba));
        }
        usuario.setApellido("");
        usuario.setRol(rolAdministrador);
        usuarioRepository.saveAndFlush(usuario);
        guardarAuditoria(idAdministrador, null, null);
    }

    @Override
    @Transactional
    public void cambiarContrasena(Long idAdministrador, Long idUsuario, String contrasena, String confirmacion) {
        rolRepository.bloquearPorNombre(ROL_ADMINISTRADOR);
        verificarCuenta(idAdministrador);
        UsuarioEntity cuentaDestino = buscarUsuario(idUsuario);
        validarContrasena(contrasena);
        if (!contrasena.equals(confirmacion)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Las contraseñas deben coincidir.");
        }
        String contrasenaCodificada = "{pbkdf2@SpringSecurity_v5_8}" + codificadorContrasenas.encode(contrasena);
        cuentaDestino.setContrasena(contrasenaCodificada);
        usuarioRepository.saveAndFlush(cuentaDestino);
        guardarAuditoria(idAdministrador, null, null);
    }

    @Override
    @Transactional
    public void cambiarEstado(Long idAdministrador, Long idUsuario, Boolean nuevoEstado) {
        rolRepository.bloquearPorNombre(ROL_ADMINISTRADOR);
        verificarCuenta(idAdministrador);
        if (idAdministrador.equals(idUsuario)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No puedes cambiar el estado de tu propia cuenta.");
        }
        if (nuevoEstado == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        UsuarioEntity usuario = buscarUsuario(idUsuario);
        boolean estadoAnterior = usuario.isEstado();
        if (estadoAnterior != nuevoEstado) {
            usuario.setEstado(nuevoEstado);
            usuarioRepository.saveAndFlush(usuario);
            guardarAuditoria(idAdministrador, Map.of("activo", estadoAnterior),
                    Map.of("activo", nuevoEstado, "seccion", "usuarios", "idRegistro", idUsuario));
        }
    }

    private UsuarioEntity buscarUsuario(Long idUsuario) {
        UsuarioEntity usuario = usuarioRepository.bloquearPorId(idUsuario).orElse(null);
        if (usuario == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return usuario;
    }

    private void validarContrasena(String contrasena) {
        if (contrasena == null || contrasena.length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña debe tener al menos seis dígitos.");
        }
        for (int posicion = 0; posicion < contrasena.length(); posicion++) {
            char caracter = contrasena.charAt(posicion);
            if (caracter < '0' || caracter > '9') {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña solo puede contener dígitos.");
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaAdministracion consultar(Long idAdministrador, String seccion, int pagina, String buscar) {
        verificarCuenta(idAdministrador);
        if (pagina < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        int limite = TAMANO_PAGINA + 1;
        long desplazamiento = (long) pagina * TAMANO_PAGINA;
        List<Map<String, Object>> filas;
        if ("resumen".equals(seccion)) {
            if (pagina == 0) {
                filas = listarResumen();
            } else {
                filas = List.of();
            }
        } else if ("usuarios".equals(seccion)) {
            filas = administradorRepository.buscarUsuariosPorCorreo(buscar.strip(), limite, desplazamiento);
        } else if ("propiedades".equals(seccion)) {
            filas = administradorRepository.listarPropiedades(limite, desplazamiento);
        } else if ("alquileres".equals(seccion)) {
            filas = administradorRepository.listarAlquileres(limite, desplazamiento);
        } else if ("resenas".equals(seccion)) {
            filas = administradorRepository.listarResenas(limite, desplazamiento);
        } else if ("auditoria".equals(seccion)) {
            filas = auditoriaRepository.listarHistorial(limite, desplazamiento);
        } else {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        if (filas.size() > TAMANO_PAGINA) {
            return new PaginaAdministracion(filas.subList(0, TAMANO_PAGINA), true);
        }
        return new PaginaAdministracion(filas, false);
    }

    private void guardarAuditoria(Long idAdministrador, Map<String, Object> datosAnteriores,
            Map<String, Object> datosNuevos) {
        AuditoriaEntity auditoria = new AuditoriaEntity();
        auditoria.setIdUsuarioEditar(idAdministrador);
        auditoria.setDatosAnteriores(datosAnteriores);
        auditoria.setDatosNuevos(datosNuevos);
        auditoria.setEstado(true);
        auditoriaRepository.save(auditoria);
    }

    private List<Map<String, Object>> listarResumen() {
        return List.of(
                Map.of("indicador", "Estudiantes", "total", administradorRepository.contarEstudiantes()),
                Map.of("indicador", "Arrendadores", "total", administradorRepository.contarArrendadores()),
                Map.of("indicador", "Propiedades", "total", administradorRepository.contarPropiedades()),
                Map.of("indicador", "Solicitudes de alquiler", "total", administradorRepository.contarSolicitudes())
        );
    }
}
