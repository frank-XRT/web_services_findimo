package com.findimo.api.Controller;

import java.util.Iterator;
import java.util.Optional;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.findimo.api.Entity.PropiedadEntity;
import com.findimo.api.Entity.UsuarioEntity;
import com.findimo.api.Repository.PropiedadRepository;
import com.findimo.api.Repository.UsuarioRepository;

@RestController
@RequestMapping("/api/usuarios/favoritos/cuenta/{cuenta}")
public class FavoritosCuentaController {

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private PropiedadRepository propiedades;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<Set<Long>> listar(
            @PathVariable("cuenta") Long cuenta,
            HttpServletRequest peticion) {

        verificarCuenta(cuenta, peticion);

        Optional<UsuarioEntity> usuarioEncontrado = usuarios.findById(cuenta);

        if (usuarioEncontrado.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        UsuarioEntity usuario = usuarioEncontrado.get();

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(Set.copyOf(usuario.getPropiedadesFavoritas()));
    }

    @PutMapping("/{idPropiedad}")
    @Transactional
    public ResponseEntity<Void> guardar(
            @PathVariable("idPropiedad") Long idPropiedad,
            @PathVariable("cuenta") Long cuenta,
            @RequestParam("activo") boolean activo,
            HttpServletRequest peticion) {

        verificarCuenta(cuenta, peticion);

        Optional<UsuarioEntity> usuarioEncontrado = usuarios.bloquearPorId(cuenta);

        if (usuarioEncontrado.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        UsuarioEntity usuario = usuarioEncontrado.get();

        if (activo) {
            Optional<PropiedadEntity> propiedadEncontrada = propiedades.findById(idPropiedad);

            if (propiedadEncontrada.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            PropiedadEntity propiedad = propiedadEncontrada.get();

            if (!usuario.getPropiedadesFavoritas().contains(idPropiedad)) {
                usuario.getFavoritos().add(propiedad);
            }
        } else {
            Iterator<PropiedadEntity> propiedadesFavoritas = usuario.getFavoritos().iterator();

            while (propiedadesFavoritas.hasNext()) {
                PropiedadEntity propiedad = propiedadesFavoritas.next();

                if (idPropiedad.equals(propiedad.getIdPropiedad())) {
                    propiedadesFavoritas.remove();
                }
            }
        }

        return ResponseEntity.noContent().build();
    }

    private void verificarCuenta(Long cuenta, HttpServletRequest peticion) {

        HttpSession sesion = peticion.getSession(false);

        if (sesion == null || !cuenta.equals(sesion.getAttribute(UsuarioController.USUARIO_EN_SESION))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }
}
