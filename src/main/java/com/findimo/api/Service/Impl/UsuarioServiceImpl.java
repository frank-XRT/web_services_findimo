package com.findimo.api.Service.Impl;

import com.findimo.api.Dto.AuditoriaRequestDto;
import com.findimo.api.Dto.ActivarPerfilDto;
import com.findimo.api.Dto.LoginRequestDto;
import com.findimo.api.Dto.RegistroUsuarioRequestDto;
import com.findimo.api.Dto.RegistroUsuarioResponseDto;
import com.findimo.api.Entity.PerfilArrendadorEntity;
import com.findimo.api.Entity.PerfilEstudianteEntity;
import com.findimo.api.Entity.RolEntity;
import com.findimo.api.Entity.UsuarioEntity;
import com.findimo.api.Repository.PerfilArrendadorRepository;
import com.findimo.api.Repository.PerfilEstudianteRepository;
import com.findimo.api.Repository.RolRepository;
import com.findimo.api.Repository.UsuarioRepository;
import com.findimo.api.Service.AuditoriaService;
import com.findimo.api.Service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class UsuarioServiceImpl implements UsuarioService {

    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private RolRepository rolRepository;
    @Autowired
    private PerfilEstudianteRepository perfilEstudianteRepository;
    @Autowired
    private PerfilArrendadorRepository perfilArrendadorRepository;
    @Autowired
    private AuditoriaService auditoriaService;
    @Autowired
    private PasswordEncoder codificadorContrasenas;

    @Override
    public void reservarCorreoDisponible(String correo) {
        if (correo == null || correo.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa un correo.");
        }
        usuarioRepository.bloquearCorreo(correo);
        if (usuarioRepository.correoRegistrado(correo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado.");
        }
    }

    @Override
    @Transactional
    public RegistroUsuarioResponseDto registrarUsuario(RegistroUsuarioRequestDto dto) {
        String nombreRol = dto.getNombreRol();
        if (!"ESTUDIANTE".equals(nombreRol) && !"ARRENDADOR".equals(nombreRol)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rol de registro inválido.");
        }
        reservarCorreoDisponible(dto.getCorreoElectronico());
        RolEntity rol = rolRepository.buscarPorNombre(nombreRol);

        UsuarioEntity usuario = new UsuarioEntity();
        usuario.setRol(rol);
        usuario.setCorreoElectronico(dto.getCorreoElectronico());
        String contrasena = dto.getContrasena();
        if (!admiteBCrypt(contrasena)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa una contraseña de hasta 72 bytes.");
        }
        usuario.setContrasena(codificadorContrasenas.encode(contrasena));
        usuario.setNombre(dto.getNombre());
        usuario.setApellido(dto.getApellido());
        usuario.setTelefono(dto.getTelefono());

        UsuarioEntity usuarioGuardado = usuarioRepository.save(usuario);

        RegistroUsuarioResponseDto respuesta = crearRespuesta(usuarioGuardado);
        if (rol != null) {
            nombreRol = rol.getNombreRol();
        }
        respuesta.setNombreRol(nombreRol);

        Map<String, Object> datosNuevos = new LinkedHashMap<>();
        datosNuevos.put("idUsuario", usuarioGuardado.getIdUsuario());
        datosNuevos.put("nombre", usuarioGuardado.getNombre());
        datosNuevos.put("apellido", usuarioGuardado.getApellido());
        datosNuevos.put("correoElectronico", usuarioGuardado.getCorreoElectronico());
        datosNuevos.put("telefono", usuarioGuardado.getTelefono());
        datosNuevos.put("nombreRol", nombreRol);

        if ("ESTUDIANTE".equals(dto.getNombreRol())) {
            PerfilEstudianteEntity perfilEstudiante = new PerfilEstudianteEntity();
            perfilEstudiante.setUsuario(usuarioGuardado);
            perfilEstudiante.setNombreUniversidad(dto.getNombreUniversidad());
            perfilEstudiante.setPresupuestoMaximo(dto.getPresupuestoMaximo());

            PerfilEstudianteEntity perfilGuardado = perfilEstudianteRepository.save(perfilEstudiante);
            respuesta.setIdPerfilEstudiante(perfilGuardado.getIdPerfilEstudiante());
            respuesta.setNombreUniversidad(perfilGuardado.getNombreUniversidad());
            respuesta.setPresupuestoMaximo(perfilGuardado.getPresupuestoMaximo());
            respuesta.setMensaje("Estudiante registrado con éxito");

            datosNuevos.put("idPerfilEstudiante", perfilGuardado.getIdPerfilEstudiante());
            datosNuevos.put("nombreUniversidad", perfilGuardado.getNombreUniversidad());
            datosNuevos.put("presupuestoMaximo", perfilGuardado.getPresupuestoMaximo());

        } else {
            PerfilArrendadorEntity perfilArrendador = new PerfilArrendadorEntity();
            perfilArrendador.setUsuario(usuarioGuardado);
            perfilArrendador.setCuentaBancaria(dto.getCuentaBancaria());

            PerfilArrendadorEntity perfilGuardado = perfilArrendadorRepository.save(perfilArrendador);
            respuesta.setIdPerfilArrendador(perfilGuardado.getIdPerfilArrendador());
            respuesta.setCuentaBancaria(perfilGuardado.getCuentaBancaria());
            respuesta.setMensaje("Arrendador registrado con éxito");

            datosNuevos.put("idPerfilArrendador", perfilGuardado.getIdPerfilArrendador());
            datosNuevos.put("cuentaBancaria", perfilGuardado.getCuentaBancaria());
        }

        AuditoriaRequestDto auditoria = new AuditoriaRequestDto();
        auditoria.setIdUsuarioEditar(null);
        auditoria.setIdUsuarioEliminar(null);
        auditoria.setDatosAnteriores(null);
        auditoria.setDatosNuevos(datosNuevos);
        auditoria.setEstado(true);

        auditoriaService.registrarAuditoria(auditoria);

        return respuesta;
    }

    @Override
    @Transactional
    public RegistroUsuarioResponseDto iniciarSesion(LoginRequestDto dto) {
        String correo = dto.getCorreoElectronico();
        String contrasena = dto.getContrasena();
        if (correo == null || contrasena == null) {
            throw new RuntimeException("Debe ingresar correo electrónico y contraseña.");
        }

        UsuarioEntity usuario = usuarioRepository.buscarPorCorreo(correo.trim()).orElse(null);
        if (usuario == null) {
            throw new RuntimeException("Usuario no encontrado con el correo: " + correo);
        }

        String contrasenaGuardada = usuario.getContrasena();
        boolean estaCodificada = contrasenaGuardada.matches("\\{bcrypt}\\$2[aby]\\$[0-9]{2}\\$[./A-Za-z0-9]{53}");
        boolean coincide;
        if (estaCodificada) {
            coincide = codificadorContrasenas.matches(contrasena, contrasenaGuardada);
        } else {
            coincide = contrasena.equals(contrasenaGuardada);
        }
        if (!coincide) {
            throw new RuntimeException("Contraseña incorrecta.");
        }

        if (!usuario.isEstado()) {
            throw new RuntimeException("Tu cuenta está desactivada.");
        }

        // Las cuentas antiguas se actualizan a BCrypt al iniciar sesión.
        if (!estaCodificada && admiteBCrypt(contrasena)) {
            String contrasenaCodificada = codificadorContrasenas.encode(contrasenaGuardada);
            int cuentasActualizadas = usuarioRepository.migrarContrasenaAnterior(
                    usuario.getIdUsuario(), contrasenaGuardada, contrasenaCodificada);
            if (cuentasActualizadas == 0) {
                throw new RuntimeException("Vuelve a iniciar sesión.");
            }
        }

        return describirCuenta(usuario);
    }

    private boolean admiteBCrypt(String contrasena) {
        if (contrasena == null || contrasena.isEmpty()) {
            return false;
        }
        int longitudEnBytes = contrasena.getBytes(StandardCharsets.UTF_8).length;
        return longitudEnBytes <= 72;
    }

    @Override
    @Transactional
    public void actualizarContrasenaPropia(Long idUsuario, String contrasena) {
        if (!admiteBCrypt(contrasena)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        String contrasenaCodificada = codificadorContrasenas.encode(contrasena);
        int cuentasActualizadas = usuarioRepository.actualizarContrasenaActiva(idUsuario, contrasenaCodificada);
        if (cuentasActualizadas == 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    @Override
    @Transactional
    public RegistroUsuarioResponseDto activarPerfil(Long idUsuario, ActivarPerfilDto dto) {
        UsuarioEntity usuario = usuarioRepository.bloquearPorId(idUsuario).orElse(null);
        if (usuario == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        ActivarPerfilDto.Tipo tipo = dto.getTipo();
        if (tipo == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        if (tipo == ActivarPerfilDto.Tipo.ESTUDIANTE) {
            activarPerfilEstudiante(usuario, dto);
        } else if (tipo == ActivarPerfilDto.Tipo.ARRENDADOR) {
            activarPerfilArrendador(usuario, dto);
        }

        return describirCuenta(usuario);
    }

    private void activarPerfilEstudiante(UsuarioEntity usuario, ActivarPerfilDto dto) {
        if (perfilEstudianteRepository.buscarPorUsuario(usuario.getIdUsuario()).isPresent()) {
            return;
        }

        String universidad = dto.getNombreUniversidad();
        if (universidad == null || universidad.isBlank() || universidad.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        BigDecimal presupuesto = dto.getPresupuestoMaximo();
        if (presupuesto != null) {
            BigDecimal limite = new BigDecimal("99999999.99");
            if (presupuesto.signum() <= 0 || presupuesto.scale() > 2 || presupuesto.compareTo(limite) > 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            }
        }

        PerfilEstudianteEntity perfil = new PerfilEstudianteEntity();
        perfil.setUsuario(usuario);
        perfil.setNombreUniversidad(universidad.strip());
        perfil.setPresupuestoMaximo(presupuesto);
        perfilEstudianteRepository.save(perfil);
    }

    private void activarPerfilArrendador(UsuarioEntity usuario, ActivarPerfilDto dto) {
        if (perfilArrendadorRepository.buscarPorUsuario(usuario.getIdUsuario()).isPresent()) {
            return;
        }

        String cuentaBancaria = dto.getCuentaBancaria();
        if (cuentaBancaria == null || cuentaBancaria.isBlank() || cuentaBancaria.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        PerfilArrendadorEntity perfil = new PerfilArrendadorEntity();
        perfil.setUsuario(usuario);
        perfil.setCuentaBancaria(cuentaBancaria.strip());
        perfilArrendadorRepository.save(perfil);
    }

    private RegistroUsuarioResponseDto describirCuenta(UsuarioEntity usuario) {
        RegistroUsuarioResponseDto respuesta = crearRespuesta(usuario);
        RolEntity rol = usuario.getRol();
        if (rol != null) {
            respuesta.setNombreRol(rol.getNombreRol());
        }

        Long idUsuario = usuario.getIdUsuario();
        PerfilEstudianteEntity estudiante = perfilEstudianteRepository.buscarPorUsuario(idUsuario).orElse(null);
        if (estudiante != null) {
            respuesta.setIdPerfilEstudiante(estudiante.getIdPerfilEstudiante());
            respuesta.setNombreUniversidad(estudiante.getNombreUniversidad());
            respuesta.setPresupuestoMaximo(estudiante.getPresupuestoMaximo());
        }

        PerfilArrendadorEntity arrendador = perfilArrendadorRepository.buscarPorUsuario(idUsuario).orElse(null);
        if (arrendador != null) {
            respuesta.setIdPerfilArrendador(arrendador.getIdPerfilArrendador());
            respuesta.setCuentaBancaria(arrendador.getCuentaBancaria());
        }
        return respuesta;
    }

    private RegistroUsuarioResponseDto crearRespuesta(UsuarioEntity usuario) {
        RegistroUsuarioResponseDto respuesta = new RegistroUsuarioResponseDto();
        respuesta.setIdUsuario(usuario.getIdUsuario());
        respuesta.setNombre(usuario.getNombre());
        respuesta.setApellido(usuario.getApellido());
        respuesta.setCorreoElectronico(usuario.getCorreoElectronico());
        respuesta.setTelefono(usuario.getTelefono());
        return respuesta;
    }
}
