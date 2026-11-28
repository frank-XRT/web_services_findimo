package com.findimo.api.Controller;

import com.findimo.api.Service.AdministradorService;
import com.findimo.api.Dto.PaginaAdminDto;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdministradorController {
    @Autowired
    private AdministradorService administrador;

    static Long cuentaEnSesion(HttpServletRequest request) {
        HttpSession sesion = request.getSession(false);
        if (sesion == null) {
            return null;
        }

        Object usuario = sesion.getAttribute(UsuarioController.USUARIO_EN_SESION);
        if (usuario instanceof Long) {
            return (Long) usuario;
        }

        return null;
    }

    public static class CambioEstado {

        private Boolean activo;

        public CambioEstado() {
        }

        public Boolean getActivo() {
            return activo;
        }

        public void setActivo(Boolean activo) {
            this.activo = activo;
        }
    }

    @PatchMapping("/{seccion}/{id}/estado")
    public ResponseEntity<Void> cambiarEstado(
            @PathVariable String seccion,
            @PathVariable Long id,
            @RequestBody CambioEstado cambio,
            HttpServletRequest request) {

        Long cuenta = cuentaEnSesion(request);

        Boolean activo = cambio.getActivo();

        administrador.cambiarEstado(cuenta, seccion, id, activo);

        return ResponseEntity.noContent().build();
    }

    public static class NuevaContrasena {

        private String contrasena;
        private String confirmacion;

        public NuevaContrasena() {
        }

        public String getContrasena() {
            return contrasena;
        }

        public void setContrasena(String contrasena) {
            this.contrasena = contrasena;
        }

        public String getConfirmacion() {
            return confirmacion;
        }

        public void setConfirmacion(String confirmacion) {
            this.confirmacion = confirmacion;
        }
    }

    @PatchMapping("/usuarios/{id}/contrasena")
    public ResponseEntity<Void> cambiarContrasena(
            @PathVariable Long id,
            @RequestBody NuevaContrasena datos,
            HttpServletRequest request) {

        Long cuenta = cuentaEnSesion(request);
        String contrasena = datos.getContrasena();
        String confirmacion = datos.getConfirmacion();

        administrador.cambiarContrasena(cuenta, id, contrasena, confirmacion);

        return ResponseEntity.noContent().build();
    }

    public static class NuevaCuenta {

        private String correo;
        private String contrasena;
        private String confirmacion;

        public NuevaCuenta() {
        }

        public String getCorreo() {
            return correo;
        }

        public void setCorreo(String correo) {
            this.correo = correo;
        }

        public String getContrasena() {
            return contrasena;
        }

        public void setContrasena(String contrasena) {
            this.contrasena = contrasena;
        }

        public String getConfirmacion() {
            return confirmacion;
        }

        public void setConfirmacion(String confirmacion) {
            this.confirmacion = confirmacion;
        }
    }

    @PostMapping("/administradores")
    public ResponseEntity<Void> crearAdministrador(
            @RequestBody NuevaCuenta datos,
            HttpServletRequest request) {

        Long cuenta = cuentaEnSesion(request);

        String correo = datos.getCorreo();
        String contrasena = datos.getContrasena();
        String confirmacion = datos.getConfirmacion();

        administrador.crearAdministrador(
                cuenta, correo, contrasena, confirmacion
        );

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/{seccion}")
    public ResponseEntity<PaginaAdminDto> consultar(
            @PathVariable String seccion,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "") String buscar,
            HttpServletRequest request) {

        Long cuenta = cuentaEnSesion(request);

        PaginaAdminDto resultado = administrador.consultar(
                cuenta, seccion, pagina, buscar
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(resultado);
    }
}
