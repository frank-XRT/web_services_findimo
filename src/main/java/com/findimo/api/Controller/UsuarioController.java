package com.findimo.api.Controller;

import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.findimo.api.Dto.ActivarPerfilDto;
import com.findimo.api.Dto.LoginRequestDto;
import com.findimo.api.Dto.RegistroUsuarioRequestDto;
import com.findimo.api.Dto.RegistroUsuarioResponseDto;
import com.findimo.api.Service.UsuarioService;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    static final String USUARIO_EN_SESION = "idUsuario";

    @Autowired
    private UsuarioService usuarioService;

    @PostMapping("/registro")
    public RegistroUsuarioResponseDto registrarUsuario(
            @RequestBody RegistroUsuarioRequestDto dto,
            HttpServletRequest peticion) {

        RegistroUsuarioResponseDto usuario = usuarioService.registrarUsuario(dto);

        iniciarSesionHttp(peticion, usuario);

        return usuario;
    }

    @PostMapping("/login")
    public ResponseEntity<?> iniciarSesion(
            @RequestBody LoginRequestDto dto,
            HttpServletRequest peticion) {

        try {
            RegistroUsuarioResponseDto usuario = usuarioService.iniciarSesion(dto);
            iniciarSesionHttp(peticion, usuario);

            return ResponseEntity.ok(usuario);
        } catch (RuntimeException error) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("mensaje", error.getMessage()));
        }
    }

    @PatchMapping("/contrasena")
    public ResponseEntity<Void> actualizarContrasena(
            @RequestBody ContrasenaPropia datos,
            HttpServletRequest peticion) {

        HttpSession sesion = peticion.getSession(false);

        if (sesion == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        Object cuentaEnSesion = sesion.getAttribute(USUARIO_EN_SESION);

        if (!(cuentaEnSesion instanceof Long)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        Long cuenta = (Long) cuentaEnSesion;

        usuarioService.actualizarContrasenaPropia(cuenta, datos.getContrasena());

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/perfiles")
    public RegistroUsuarioResponseDto activarPerfil(
            @RequestBody ActivarPerfilDto dto,
            HttpServletRequest peticion) {

        HttpSession sesion = peticion.getSession(false);

        if (sesion == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        Object cuentaEnSesion = sesion.getAttribute(USUARIO_EN_SESION);

        if (!(cuentaEnSesion instanceof Long)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        Long cuenta = (Long) cuentaEnSesion;

        return usuarioService.activarPerfil(cuenta, dto);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> cerrarSesion(HttpServletRequest peticion) {

        HttpSession sesion = peticion.getSession(false);

        if (sesion != null) {
            sesion.invalidate();
        }

        return ResponseEntity.noContent().build();
    }

    private void iniciarSesionHttp(HttpServletRequest peticion, RegistroUsuarioResponseDto usuario) {

        HttpSession sesion = peticion.getSession(true);
        peticion.changeSessionId();

        Long idUsuario = usuario.getIdUsuario();
        sesion.setAttribute(USUARIO_EN_SESION, idUsuario);
    }

    public static class ContrasenaPropia {

        private String contrasena;

        public ContrasenaPropia() {
        }

        public String getContrasena() {
            return contrasena;
        }

        public void setContrasena(String contrasena) {
            this.contrasena = contrasena;
        }
    }
}
