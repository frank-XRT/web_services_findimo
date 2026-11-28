package com.findimo.api.Controller;

import java.util.List;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.findimo.api.Dto.ConfirmarFinalizacionDto;
import com.findimo.api.Dto.ConversacionDto;
import com.findimo.api.Dto.DecisionReservaDto;
import com.findimo.api.Dto.MensajeDto;
import com.findimo.api.Dto.NuevaResenaDto;
import com.findimo.api.Dto.PerfilEstudianteDto;
import com.findimo.api.Dto.ResenaEstudianteDto;
import com.findimo.api.Dto.TextoMensajeDto;
import com.findimo.api.Entity.MensajeAlquilerEntity;
import com.findimo.api.Entity.SolicitudAlquilerEntity;
import com.findimo.api.Entity.UsuarioEntity;
import com.findimo.api.Entity.ResenaEntity;
import com.findimo.api.Repository.MensajeAlquilerRepository;
import com.findimo.api.Repository.SolicitudAlquilerRepository;
import com.findimo.api.Repository.ResenaRepository;
import com.findimo.api.Repository.PropiedadRepository;

@RestController
@RequestMapping("/api/mensajes")
public class MensajesController {

    @Autowired
    private SolicitudAlquilerRepository solicitudes;

    @Autowired
    private MensajeAlquilerRepository mensajes;

    @Autowired
    private ResenaRepository resenas;

    @Autowired
    private PropiedadRepository propiedades;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<ConversacionDto>> listar(@RequestParam("cuenta") Long cuenta, HttpServletRequest request) {
        verificarSesion(cuenta, request);
        var conversaciones = solicitudes.listarConversaciones(cuenta).stream()
                .map(solicitud -> resumir(solicitud, cuenta)).toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(conversaciones);
    }

    @GetMapping("/{idSolicitud}")
    @Transactional(readOnly = true)
    public ResponseEntity<List<MensajeDto>> leer(@PathVariable("idSolicitud") Long idSolicitud,
            @RequestParam("cuenta") Long cuenta, HttpServletRequest request) {
        verificarSesion(cuenta, request);
        verificarParticipante(buscar(idSolicitud), cuenta);

        var historial = mensajes.listarRecientesPorSolicitud(idSolicitud)
                .reversed().stream().map(mensaje -> convertir(mensaje, cuenta)).toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(historial);
    }

    @PostMapping("/{idSolicitud}")
    @Transactional
    public MensajeDto enviar(@PathVariable("idSolicitud") Long idSolicitud,
            @RequestParam("cuenta") Long cuenta, @RequestBody TextoMensajeDto cuerpo, HttpServletRequest request) {
        verificarSesion(cuenta, request);
        var solicitud = buscar(idSolicitud);
        var remitente = verificarParticipante(solicitud, cuenta);
        String texto = cuerpo.getTexto() == null ? "" : cuerpo.getTexto().strip();
        if (texto.isEmpty() || texto.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Escribe un mensaje de hasta 1000 caracteres.");
        }
        return convertir(mensajes.save(new MensajeAlquilerEntity(solicitud, remitente, texto)), cuenta);
    }

    @GetMapping("/{idSolicitud}/estudiante")
    @Transactional(readOnly = true)
    public ResponseEntity<PerfilEstudianteDto> perfilEstudiante(@PathVariable("idSolicitud") Long idSolicitud,
            @RequestParam("cuenta") Long cuenta, HttpServletRequest request) {
        verificarSesion(cuenta, request);
        var solicitud = buscar(idSolicitud);
        verificarArrendador(solicitud, cuenta);
        var estudiante = solicitud.getPerfilEstudiante();
        var usuario = estudiante.getUsuario();
        var recibidas = resenas.listarRecibidasRecientes(usuario.getIdUsuario())
                .stream().map(resena -> new ResenaEstudianteDto(resena.getIdResena(), resena.getCalificacion(),
                        resena.getComentario(), resena.getFechaCreacion())).toList();
        var perfil = new PerfilEstudianteDto(nombre(usuario), estudiante.getNombreUniversidad(), recibidas);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(perfil);
    }

    @PutMapping("/{idSolicitud}/reserva")
    @Transactional
    public ConversacionDto gestionarReserva(@PathVariable("idSolicitud") Long idSolicitud,
            @RequestParam("cuenta") Long cuenta, @RequestBody DecisionReservaDto decision, HttpServletRequest request) {
        verificarSesion(cuenta, request);
        var solicitud = solicitudes.bloquearPorId(idSolicitud)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        verificarParticipante(solicitud, cuenta);
        String estado = decision.getEstado();
        if (!"PENDIENTE".equals(estado) && !"CONFIRMADA".equals(estado) && !"RECHAZADA".equals(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        boolean esArrendador = cuenta.equals(arrendador(solicitud).getIdUsuario());
        boolean esSolicitante = esArrendador == solicitud.isReservaIniciadaPorArrendador();
        String actual = solicitud.getReserva();
        boolean reabrir = "CANCELADA".equals(solicitud.getSituacion());
        if ("PENDIENTE".equals(estado)) {
            if ("PENDIENTE".equals(actual) && esSolicitante) return resumir(solicitud, cuenta);
            if (actual != null && !"RECHAZADA".equals(actual)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT);
            }
        } else {
            if (esSolicitante) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            if (estado.equals(actual)) return resumir(solicitud, cuenta);
            if (!"PENDIENTE".equals(actual)) throw new ResponseStatusException(HttpStatus.CONFLICT);
        }

        if (!"RECHAZADA".equals(estado)) {
            Long idPropiedad = solicitud.getPropiedad().getIdPropiedad();
            var vivienda = propiedades.bloquearPorId(idPropiedad)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            if (!Boolean.TRUE.equals(vivienda.getEstado())
                    || solicitudes.existeReserva(idPropiedad, "CONFIRMADA")) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "La vivienda ya no está disponible.");
            }
            if (reabrir && !solicitudes.buscarSolicitudesVigentes(
                    solicitud.getPerfilEstudiante().getIdPerfilEstudiante(), idPropiedad).isEmpty()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya hay una solicitud vigente para esta vivienda.");
            }
        }

        if ("PENDIENTE".equals(estado)) {
            solicitud.iniciarReserva(esArrendador);
        } else {
            solicitud.setEstado(estado);
        }
        return resumir(solicitud, cuenta);
    }

    @PutMapping("/{idSolicitud}/finalizar-alquiler")
    @Transactional
    public ConversacionDto finalizarAlquiler(@PathVariable("idSolicitud") Long idSolicitud,
            @RequestParam("cuenta") Long cuenta, @RequestBody ConfirmarFinalizacionDto confirmacion,
            HttpServletRequest request) {
        verificarSesion(cuenta, request);
        var solicitud = bloquearSolicitud(idSolicitud);
        verificarArrendador(solicitud, cuenta);
        if (confirmacion.getCodigo() == null || !("LIBERAR-" + idSolicitud).equals(confirmacion.getCodigo().strip())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El código de confirmación no coincide.");
        }
        if ("FINALIZADA".equals(solicitud.getReserva())) return resumir(solicitud, cuenta);
        if (!"CONFIRMADA".equals(solicitud.getReserva())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        solicitud.finalizarReserva();
        return resumir(solicitud, cuenta);
    }

    @PostMapping("/{idSolicitud}/resena-{destino:estudiante|arrendador|vivienda}")
    @Transactional
    public ConversacionDto dejarResena(@PathVariable("idSolicitud") Long idSolicitud,
            @PathVariable("destino") String destino,
            @RequestParam("cuenta") Long cuenta, @RequestBody NuevaResenaDto datos, HttpServletRequest request) {
        verificarSesion(cuenta, request);
        var solicitud = bloquearSolicitud(idSolicitud);
        var autor = verificarParticipante(solicitud, cuenta);
        var propietario = arrendador(solicitud);
        var estudiante = solicitud.getPerfilEstudiante().getUsuario();
        boolean esArrendador = cuenta.equals(propietario.getIdUsuario());
        boolean esVivienda = destino.equals("vivienda");
        if (esArrendador != destino.equals("estudiante") || propietario.getIdUsuario().equals(estudiante.getIdUsuario())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!"FINALIZADA".equals(solicitud.getReserva())
                || resenaRegistrada(idSolicitud, cuenta, esVivienda)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        String comentario = datos.getComentario() == null ? "" : datos.getComentario().strip();
        if (datos.getCalificacion() == null || datos.getCalificacion() < 1 || datos.getCalificacion() > 5 || comentario.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        var resena = new ResenaEntity();
        resena.setSolicitudAlquiler(solicitud);
        resena.setUsuarioAutor(autor);
        resena.setUsuarioObjetivo(esVivienda ? null : esArrendador ? estudiante : propietario);
        resena.setPropiedad(solicitud.getPropiedad());
        resena.setCalificacion(datos.getCalificacion());
        resena.setComentario(comentario);
        resena.setEstado(true);
        resenas.save(resena);
        return resumir(solicitud, cuenta);
    }

    private SolicitudAlquilerEntity bloquearSolicitud(Long idSolicitud) {
        return solicitudes.bloquearPorId(idSolicitud)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void verificarArrendador(SolicitudAlquilerEntity solicitud, Long cuenta) {
        var propietario = arrendador(solicitud);
        if (propietario == null || !cuenta.equals(propietario.getIdUsuario())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    private ConversacionDto resumir(SolicitudAlquilerEntity solicitud, Long cuenta) {
        var propietario = arrendador(solicitud);
        var estudiante = solicitud.getPerfilEstudiante().getUsuario();
        boolean esArrendador = cuenta.equals(propietario.getIdUsuario());
        var vivienda = solicitud.getPropiedad();
        return new ConversacionDto(solicitud.getIdSolicitudAlquiler(), vivienda.getIdPropiedad(), vivienda.getTitulo(),
                vivienda.getDistrito(), nombre(esArrendador ? estudiante : propietario),
                solicitud.getSituacion(), esArrendador, solicitud.getReserva(), solicitud.getReservaFinalizadaEn(),
                "FINALIZADA".equals(solicitud.getReserva())
                        && resenaRegistrada(solicitud.getIdSolicitudAlquiler(), cuenta, false),
                !esArrendador && "FINALIZADA".equals(solicitud.getReserva())
                        && resenaRegistrada(solicitud.getIdSolicitudAlquiler(), cuenta, true),
                "PENDIENTE".equals(solicitud.getReserva()) && esArrendador == solicitud.isReservaIniciadaPorArrendador());
    }

    private boolean resenaRegistrada(Long idSolicitud, Long idAutor, boolean esVivienda) {
        return esVivienda
                ? resenas.existeResenaDePropiedad(idSolicitud, idAutor)
                : resenas.existeResenaDeUsuario(idSolicitud, idAutor);
    }

    private String nombre(UsuarioEntity usuario) {
        return ((usuario.getNombre() == null ? "" : usuario.getNombre()) + " "
                + (usuario.getApellido() == null ? "" : usuario.getApellido())).strip();
    }

    private void verificarSesion(Long cuenta, HttpServletRequest request) {
        var sesion = request.getSession(false);
        if (sesion == null || !cuenta.equals(sesion.getAttribute(UsuarioController.USUARIO_EN_SESION))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }

    private SolicitudAlquilerEntity buscar(Long idSolicitud) {
        return solicitudes.findById(idSolicitud)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private UsuarioEntity verificarParticipante(SolicitudAlquilerEntity solicitud, Long cuenta) {
        var estudiante = solicitud.getPerfilEstudiante().getUsuario();
        var arrendador = arrendador(solicitud);
        if (arrendador != null) {
            if (cuenta.equals(estudiante.getIdUsuario())) return estudiante;
            if (cuenta.equals(arrendador.getIdUsuario())) return arrendador;
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    private UsuarioEntity arrendador(SolicitudAlquilerEntity solicitud) {
        var perfil = solicitud.getPropiedad().getPerfilArrendador();
        return perfil == null ? null : perfil.getUsuario();
    }

    private MensajeDto convertir(MensajeAlquilerEntity mensaje, Long cuenta) {
        return new MensajeDto(mensaje.getIdMensaje(), cuenta.equals(mensaje.getRemitente().getIdUsuario()),
                mensaje.getTexto(), mensaje.getFecha());
    }
}
