package com.findimo.api.Service.Impl;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.findimo.api.Dto.PaginaAdminDto;
import com.findimo.api.Entity.AuditoriaEntity;
import com.findimo.api.Entity.PropiedadEntity;
import com.findimo.api.Entity.ResenaEntity;
import com.findimo.api.Entity.RolEntity;
import com.findimo.api.Entity.UsuarioEntity;
import com.findimo.api.Repository.AdministradorRepository;
import com.findimo.api.Repository.AuditoriaRepository;
import com.findimo.api.Repository.PropiedadRepository;
import com.findimo.api.Repository.ResenaRepository;
import com.findimo.api.Repository.RolRepository;
import com.findimo.api.Repository.UsuarioRepository;
import com.findimo.api.Service.AdministradorService;
import com.findimo.api.Service.UsuarioService;

@Service
public class AdministradorServiceImpl implements AdministradorService {

    private static final String ROL_ADMINISTRADOR = "ADMINISTRADOR";
    private static final int TAMANO_PAGINA = 25;
    private static final Pattern CORREO_VALIDO = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");

    private final AdministradorRepository administradorRepository;
    private final AuditoriaRepository auditoriaRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final PropiedadRepository propiedadRepository;
    private final ResenaRepository resenaRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder codificadorContrasenas;

    public AdministradorServiceImpl(AdministradorRepository administradorRepository,
            AuditoriaRepository auditoriaRepository, UsuarioRepository usuarioRepository, UsuarioService usuarioService,
            PropiedadRepository propiedadRepository, ResenaRepository resenaRepository, RolRepository rolRepository,
            PasswordEncoder codificadorContrasenas) {
        this.administradorRepository = administradorRepository;
        this.auditoriaRepository = auditoriaRepository;
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.propiedadRepository = propiedadRepository;
        this.resenaRepository = resenaRepository;
        this.rolRepository = rolRepository;
        this.codificadorContrasenas = codificadorContrasenas;
    }

    @Override
    @Transactional(readOnly = true)
    public void verificarCuenta(Long idCuenta) {
        validarAdministrador(idCuenta);
    }

    private void validarAdministrador(Long idAdministrador) {
        if (idAdministrador == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        UsuarioEntity usuario = usuarioRepository.findById(idAdministrador).orElse(null);
        if (usuario == null || !usuario.isEstado() || !tieneRolAdministrador(usuario)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private boolean tieneRolAdministrador(UsuarioEntity usuario) {
        return ROL_ADMINISTRADOR.equals(usuario.getRol().getNombreRol());
    }

    @Override
    @Transactional
    public void crearAdministrador(Long idAdministrador, String correo, String contrasena, String confirmacion) {
        RolEntity rolAdministrador = rolRepository.bloquearPorNombre(ROL_ADMINISTRADOR);
        validarAdministrador(idAdministrador);
        String correoCuenta = correo == null ? "" : correo.strip();
        if (correoCuenta.length() > 255 || !CORREO_VALIDO.matcher(correoCuenta).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa un correo válido para la cuenta.");
        }
        validarContrasena(contrasena, confirmacion);
        usuarioService.reservarCorreoDisponible(correoCuenta);

        String contrasenaCodificada = codificadorContrasenas.encode(contrasena);
        int posicionArroba = correoCuenta.indexOf('@');
        String nombreUsuario = correoCuenta.substring(0, posicionArroba);

        UsuarioEntity usuario = new UsuarioEntity();
        usuario.setCorreoElectronico(correoCuenta);
        usuario.setContrasena(contrasenaCodificada);
        usuario.setNombre(nombreUsuario);
        usuario.setApellido("");
        usuario.setRol(rolAdministrador);
        usuarioRepository.saveAndFlush(usuario);
        guardarAuditoria(idAdministrador, null,
                Map.of("accion", "crear_administrador", "seccion", "usuarios",
                        "idRegistro", usuario.getIdUsuario(), "rol", ROL_ADMINISTRADOR));
    }

    @Override
    @Transactional
    public void cambiarContrasena(Long idAdministrador, Long idUsuario, String contrasena, String confirmacion) {
        rolRepository.bloquearPorNombre(ROL_ADMINISTRADOR);
        validarAdministrador(idAdministrador);
        UsuarioEntity cuentaDestino = buscarUsuario(idUsuario);
        validarContrasena(contrasena, confirmacion);
        String contrasenaCodificada = codificadorContrasenas.encode(contrasena);
        cuentaDestino.setContrasena(contrasenaCodificada);
        usuarioRepository.saveAndFlush(cuentaDestino);
        guardarAuditoria(idAdministrador, null,
                Map.of("accion", "cambiar_contrasena", "seccion", "usuarios", "idRegistro", idUsuario));
    }

    @Override
    @Transactional
    public void cambiarEstado(Long idAdministrador, String seccion, Long idRegistro, Boolean nuevoEstado) {
        if ("usuarios".equals(seccion)) {
            rolRepository.bloquearPorNombre(ROL_ADMINISTRADOR);
        }
        validarAdministrador(idAdministrador);
        if (nuevoEstado == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        switch (seccion) {
            case "usuarios":
                cambiarEstadoUsuario(idAdministrador, idRegistro, nuevoEstado);
                break;
            case "propiedades":
                cambiarEstadoPropiedad(idAdministrador, idRegistro, nuevoEstado);
                break;
            case "resenas":
                cambiarEstadoResena(idAdministrador, idRegistro, nuevoEstado);
                break;
            default:
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    private void cambiarEstadoUsuario(Long idAdministrador, Long idUsuario, boolean nuevoEstado) {
        if (idAdministrador.equals(idUsuario)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No puedes cambiar el estado de tu propia cuenta.");
        }
        UsuarioEntity usuario = buscarUsuario(idUsuario);
        boolean estadoAnterior = usuario.isEstado();
        if (estadoAnterior == nuevoEstado) {
            return;
        }

        usuario.setEstado(nuevoEstado);
        usuarioRepository.saveAndFlush(usuario);
        registrarEstado(idAdministrador, "usuarios", idUsuario, estadoAnterior, nuevoEstado);
    }

    private void cambiarEstadoPropiedad(Long idAdministrador, Long idPropiedad, boolean nuevoEstado) {
        PropiedadEntity propiedad = propiedadRepository.bloquearPorId(idPropiedad).orElse(null);
        if (propiedad == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        boolean estadoAnterior = propiedad.getEstado();
        if (estadoAnterior == nuevoEstado) {
            return;
        }

        propiedad.setEstado(nuevoEstado);
        propiedad.setDesactivadaPorArrendador(false);
        propiedadRepository.saveAndFlush(propiedad);
        registrarEstado(idAdministrador, "propiedades", idPropiedad, estadoAnterior, nuevoEstado);
    }

    private void cambiarEstadoResena(Long idAdministrador, Long idResena, boolean nuevoEstado) {
        ResenaEntity resena = resenaRepository.bloquearPorId(idResena).orElse(null);
        if (resena == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        boolean estadoAnterior = resena.getEstado();
        if (estadoAnterior == nuevoEstado) {
            return;
        }

        resena.setEstado(nuevoEstado);
        resenaRepository.saveAndFlush(resena);
        registrarEstado(idAdministrador, "resenas", idResena, estadoAnterior, nuevoEstado);
    }

    private UsuarioEntity buscarUsuario(Long idUsuario) {
        UsuarioEntity usuario = usuarioRepository.bloquearPorId(idUsuario).orElse(null);
        if (usuario == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return usuario;
    }

    private void validarContrasena(String contrasena, String confirmacion) {
        if (contrasena == null || contrasena.isEmpty() || contrasena.getBytes(StandardCharsets.UTF_8).length > 72
                || !contrasena.equals(confirmacion)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ingresa una contraseña de hasta 72 bytes y confírmala exactamente.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaAdminDto consultar(Long idAdministrador, String seccion, int pagina, String buscar) {
        validarAdministrador(idAdministrador);
        if (pagina < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        int limite = TAMANO_PAGINA + 1;
        long desplazamiento = (long) pagina * TAMANO_PAGINA;
        List<Map<String, Object>> filas = switch (seccion) {
            case "resumen" -> pagina == 0 ? listarResumen() : List.of();
            case "usuarios", "administradores" -> consultarUsuarios(
                    "administradores".equals(seccion), buscar.strip(), limite, desplazamiento);
            case "propiedades" -> administradorRepository.listarPropiedades(limite, desplazamiento);
            case "alquileres" -> administradorRepository.listarAlquileres(limite, desplazamiento);
            case "resenas" -> administradorRepository.listarResenas(limite, desplazamiento);
            case "auditoria" -> auditoriaRepository.listarHistorial(limite, desplazamiento);
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        };

        boolean haySiguiente = filas.size() > TAMANO_PAGINA;
        if (haySiguiente) {
            filas = filas.subList(0, TAMANO_PAGINA);
        }
        return new PaginaAdminDto(filas, haySiguiente);
    }

    private void registrarEstado(Long administrador, String seccion, Long id, boolean anterior, boolean activo) {
        guardarAuditoria(administrador, Map.of("activo", anterior),
                Map.of("seccion", seccion, "idRegistro", id, "activo", activo));
    }

    private void guardarAuditoria(Long administrador, Map<String, Object> anteriores, Map<String, Object> nuevos) {
        AuditoriaEntity auditoria = new AuditoriaEntity();
        auditoria.setIdUsuarioEditar(administrador);
        auditoria.setDatosAnteriores(anteriores);
        auditoria.setDatosNuevos(nuevos);
        auditoria.setEstado(true);
        auditoriaRepository.save(auditoria);
    }

    private List<Map<String, Object>> consultarUsuarios(boolean soloAdministradores, String buscar,
            int limite, long desplazamiento) {
        if (buscar.isEmpty()) {
            return administradorRepository.listarUsuarios(soloAdministradores, limite, desplazamiento);
        }
        return administradorRepository.buscarUsuarios(soloAdministradores, buscar, limite, desplazamiento);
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
