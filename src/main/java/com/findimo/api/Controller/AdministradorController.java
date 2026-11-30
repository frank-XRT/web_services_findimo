package com.findimo.api.Controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;

import com.findimo.api.Dto.PaginaAdministracion;
import com.findimo.api.Service.AdministradorService;

@RestController
@RequestMapping("/api/admin")
public class AdministradorController {

    @Autowired
    private AdministradorService administradorService;

    @PatchMapping("/usuarios/{id}/estado")
    public ResponseEntity<Void> cambiarEstado(
            @PathVariable("id") Long idUsuario,
            @RequestBody CambioEstado cambio,
            @SessionAttribute(name = UsuarioController.USUARIO_EN_SESION, required = false) Long idAdministrador) {

        administradorService.cambiarEstado(idAdministrador, idUsuario, cambio.getActivo());

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/usuarios/{id}/contrasena")
    public ResponseEntity<Void> cambiarContrasena(
            @PathVariable("id") Long idUsuario,
            @RequestBody NuevaContrasena datos,
            @SessionAttribute(name = UsuarioController.USUARIO_EN_SESION, required = false) Long idAdministrador) {

        administradorService.cambiarContrasena(idAdministrador, idUsuario, datos.getContrasena(), datos.getConfirmacion());

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/administradores")
    public ResponseEntity<Void> crearAdministrador(
            @RequestBody NuevaCuenta datos,
            @SessionAttribute(name = UsuarioController.USUARIO_EN_SESION, required = false) Long idAdministrador) {

        administradorService.crearAdministrador(idAdministrador, datos.getCorreo(), datos.getContrasena());

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/{seccion}")
    public ResponseEntity<PaginaAdministracion> consultar(
            @PathVariable String seccion,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "") String buscar,
            @SessionAttribute(name = UsuarioController.USUARIO_EN_SESION, required = false) Long idAdministrador) {

        PaginaAdministracion resultado = administradorService.consultar(idAdministrador, seccion, pagina, buscar);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(resultado);
    }

    public static class CambioEstado {
        private Boolean activo;

        public Boolean getActivo() {
            return activo;
        }

        public void setActivo(Boolean activo) {
            this.activo = activo;
        }
    }

    public static class NuevaContrasena {
        private String contrasena;
        private String confirmacion;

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

    public static class NuevaCuenta {
        private String correo;
        private String contrasena;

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
    }
}
