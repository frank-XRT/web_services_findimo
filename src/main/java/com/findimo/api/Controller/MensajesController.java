package com.findimo.api.Controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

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
import com.findimo.api.Entity.PerfilArrendadorEntity;
import com.findimo.api.Entity.PerfilEstudianteEntity;
import com.findimo.api.Entity.PropiedadEntity;
import com.findimo.api.Entity.ResenaEntity;
import com.findimo.api.Entity.SolicitudAlquilerEntity;
import com.findimo.api.Entity.UsuarioEntity;
import com.findimo.api.Repository.MensajeAlquilerRepository;
import com.findimo.api.Repository.PropiedadRepository;
import com.findimo.api.Repository.ResenaRepository;
import com.findimo.api.Repository.SolicitudAlquilerRepository;

@RestController
@RequestMapping("/api/mensajes/cuenta/{cuenta}")
public class MensajesController {

    @Autowired
    private SolicitudAlquilerRepository solicitudAlquilerRepository;

    @Autowired
    private MensajeAlquilerRepository mensajeAlquilerRepository;

    @Autowired
    private ResenaRepository resenaRepository;

    @Autowired
    private PropiedadRepository propiedadRepository;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<ConversacionDto>> listar(
            @PathVariable("cuenta") Long cuenta,
            HttpServletRequest peticion) {

        verificarSesion(cuenta, peticion);

        List<SolicitudAlquilerEntity> solicitudesDeLaCuenta = solicitudAlquilerRepository.listarConversaciones(cuenta);
        List<ConversacionDto> conversaciones = new ArrayList<>();

        for (SolicitudAlquilerEntity solicitud : solicitudesDeLaCuenta) {
            conversaciones.add(crearConversacionDto(solicitud, cuenta));
        }

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(conversaciones);
    }

    @GetMapping("/{idSolicitud}")
    @Transactional(readOnly = true)
    public ResponseEntity<List<MensajeDto>> leer(
            @PathVariable("idSolicitud") Long identificadorSolicitud,
            @PathVariable("cuenta") Long cuenta,
            HttpServletRequest peticion) {

        verificarSesion(cuenta, peticion);

        verificarParticipante(buscarSolicitud(identificadorSolicitud), cuenta);

        List<MensajeAlquilerEntity> mensajesRecientes = mensajeAlquilerRepository.listarRecientesPorSolicitud(identificadorSolicitud);
        List<MensajeDto> historial = new ArrayList<>();

        for (int posicion = mensajesRecientes.size() - 1; posicion >= 0; posicion--) {
            MensajeAlquilerEntity mensaje = mensajesRecientes.get(posicion);
            historial.add(crearMensajeDto(mensaje, cuenta));
        }

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(historial);
    }

    @PostMapping("/{idSolicitud}")
    @Transactional
    public MensajeDto enviar(
            @PathVariable("idSolicitud") Long identificadorSolicitud,
            @PathVariable("cuenta") Long cuenta,
            @RequestBody TextoMensajeDto cuerpo,
            HttpServletRequest peticion) {

        verificarSesion(cuenta, peticion);

        SolicitudAlquilerEntity solicitud = buscarSolicitud(identificadorSolicitud);
        UsuarioEntity remitente = verificarParticipante(solicitud, cuenta);

        String texto = cuerpo.getTexto();

        if (texto == null) {
            texto = "";
        } else {
            texto = texto.strip();
        }

        if (texto.isEmpty() || texto.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Escribe un mensaje de hasta 1000 caracteres.");
        }

        MensajeAlquilerEntity mensaje = new MensajeAlquilerEntity(solicitud, remitente, texto);
        MensajeAlquilerEntity mensajeGuardado = mensajeAlquilerRepository.save(mensaje);

        return crearMensajeDto(mensajeGuardado, cuenta);
    }

    @GetMapping("/{idSolicitud}/estudiante")
    @Transactional(readOnly = true)
    public ResponseEntity<PerfilEstudianteDto> perfilEstudiante(
            @PathVariable("idSolicitud") Long idSolicitud,
            @PathVariable("cuenta") Long cuenta,
            HttpServletRequest peticion) {

        verificarSesion(cuenta, peticion);

        SolicitudAlquilerEntity solicitud = buscarSolicitud(idSolicitud);
        verificarArrendador(solicitud, cuenta);

        PerfilEstudianteEntity estudiante = solicitud.getPerfilEstudiante();
        UsuarioEntity usuario = estudiante.getUsuario();

        String nombreCompleto = obtenerNombreCompleto(usuario);
        String universidad = estudiante.getNombreUniversidad();

        List<ResenaEntity> resenasRecientes =
                resenaRepository.listarRecibidasRecientes(usuario.getIdUsuario());

        List<ResenaEstudianteDto> resenasDelPerfil = new ArrayList<>();

        for (ResenaEntity resena : resenasRecientes) {
            ResenaEstudianteDto resenaDto = new ResenaEstudianteDto(
                    resena.getIdResena(),
                    resena.getCalificacion(),
                    resena.getComentario(),
                    resena.getFechaCreacion()
            );

            resenasDelPerfil.add(resenaDto);
        }

        PerfilEstudianteDto perfil = new PerfilEstudianteDto(
                nombreCompleto,
                universidad,
                resenasDelPerfil
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(perfil);
    }

    @PutMapping("/{idSolicitud}/reserva")
    @Transactional
    public ConversacionDto gestionarReserva(
            @PathVariable("idSolicitud") Long idSolicitud,
            @PathVariable("cuenta") Long cuenta,
            @RequestBody DecisionReservaDto decision,
            HttpServletRequest peticion) {

        verificarSesion(cuenta, peticion);

        SolicitudAlquilerEntity solicitud = bloquearSolicitud(idSolicitud);
        verificarParticipante(solicitud, cuenta);

        String estadoSolicitado = decision.getEstado();
        String estadoActual = solicitud.getReserva();

        boolean quiereIniciar = "PENDIENTE".equals(estadoSolicitado);
        boolean quiereConfirmar = "CONFIRMADA".equals(estadoSolicitado);
        boolean quiereRechazar = "RECHAZADA".equals(estadoSolicitado);

        if (!quiereIniciar && !quiereConfirmar && !quiereRechazar) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        Long idArrendador = obtenerArrendador(solicitud).getIdUsuario();
        boolean esArrendador = cuenta.equals(idArrendador);
        boolean reservaIniciadaPorArrendador = solicitud.isReservaIniciadaPorArrendador();
        boolean esQuienInicioLaReserva = esArrendador == reservaIniciadaPorArrendador;

        if (quiereIniciar) {
            if ("PENDIENTE".equals(estadoActual) && esQuienInicioLaReserva) {
                return crearConversacionDto(solicitud, cuenta);
            }

            if (estadoActual != null && !"RECHAZADA".equals(estadoActual)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT);
            }

            verificarDisponibilidadParaReserva(solicitud);
            solicitud.iniciarReserva(esArrendador);
        } else {
            if (esQuienInicioLaReserva) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }

            if (estadoSolicitado.equals(estadoActual)) {
                return crearConversacionDto(solicitud, cuenta);
            }

            if (!"PENDIENTE".equals(estadoActual)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT);
            }

            if (quiereConfirmar) {
                verificarDisponibilidadParaReserva(solicitud);
            }

            solicitud.setEstado(estadoSolicitado);
        }

        return crearConversacionDto(solicitud, cuenta);
    }

    @PutMapping("/{idSolicitud}/finalizar-alquiler")
    @Transactional
    public ConversacionDto finalizarAlquiler(
            @PathVariable("idSolicitud") Long identificadorSolicitud,
            @PathVariable("cuenta") Long cuenta,
            @RequestBody ConfirmarFinalizacionDto confirmacion,
            HttpServletRequest peticion) {

        verificarSesion(cuenta, peticion);

        SolicitudAlquilerEntity solicitud = bloquearSolicitud(identificadorSolicitud);
        verificarArrendador(solicitud, cuenta);

        String codigoEsperado = "LIBERAR-" + identificadorSolicitud;
        String codigoIngresado = confirmacion.getCodigo();

        if (codigoIngresado == null || !codigoEsperado.equals(codigoIngresado.strip())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El código de confirmación no coincide.");
        }

        if ("FINALIZADA".equals(solicitud.getReserva())) {
            return crearConversacionDto(solicitud, cuenta);
        }

        if (!"CONFIRMADA".equals(solicitud.getReserva())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }

        solicitud.finalizarReserva();

        return crearConversacionDto(solicitud, cuenta);
    }

    @PostMapping("/{idSolicitud}/resena-{destino:estudiante|arrendador|vivienda}")
    @Transactional
    public ConversacionDto dejarResena(
            @PathVariable("idSolicitud") Long identificadorSolicitud,
            @PathVariable("destino") String destino,
            @PathVariable("cuenta") Long cuenta,
            @RequestBody NuevaResenaDto datos,
            HttpServletRequest peticion) {

        verificarSesion(cuenta, peticion);

        SolicitudAlquilerEntity solicitud = bloquearSolicitud(identificadorSolicitud);
        UsuarioEntity autor = verificarParticipante(solicitud, cuenta);
        UsuarioEntity propietario = obtenerArrendador(solicitud);
        UsuarioEntity estudiante = solicitud.getPerfilEstudiante().getUsuario();
        boolean esArrendador = cuenta.equals(propietario.getIdUsuario());
        boolean esVivienda = destino.equals("vivienda");
        boolean resenaParaEstudiante = destino.equals("estudiante");
        boolean mismaPersona = propietario.getIdUsuario().equals(estudiante.getIdUsuario());

        if (esArrendador != resenaParaEstudiante || mismaPersona) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        if (!"FINALIZADA".equals(solicitud.getReserva())
                || resenaRegistrada(identificadorSolicitud, cuenta, esVivienda)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        String comentario = datos.getComentario();

        if (comentario == null) {
            comentario = "";
        } else {
            comentario = comentario.strip();
        }
        Integer calificacion = datos.getCalificacion();

        if (calificacion == null || calificacion < 1 || calificacion > 5 || comentario.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        ResenaEntity resena = new ResenaEntity();
        resena.setSolicitudAlquiler(solicitud);
        resena.setUsuarioAutor(autor);

        if (!esVivienda) {
            if (esArrendador) {
                resena.setUsuarioObjetivo(estudiante);
            } else {
                resena.setUsuarioObjetivo(propietario);
            }
        }
        resena.setPropiedad(solicitud.getPropiedad());
        resena.setCalificacion(calificacion);
        resena.setComentario(comentario);
        resena.setEstado(true);

        resenaRepository.save(resena);

        return crearConversacionDto(solicitud, cuenta);
    }

    private void verificarDisponibilidadParaReserva(SolicitudAlquilerEntity solicitud) {

        Long idPropiedad = solicitud.getPropiedad().getIdPropiedad();
        Optional<PropiedadEntity> propiedadEncontrada =
                propiedadRepository.bloquearPorId(idPropiedad);

        if (propiedadEncontrada.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        PropiedadEntity vivienda = propiedadEncontrada.get();
        boolean viviendaActiva = Boolean.TRUE.equals(vivienda.getEstado());

        if (!viviendaActiva) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "La vivienda ya no está disponible.");
        }

        boolean tieneReservaConfirmada =
                solicitudAlquilerRepository.existeReserva(idPropiedad, "CONFIRMADA");

        if (tieneReservaConfirmada) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "La vivienda ya no está disponible.");
        }

        if ("CANCELADA".equals(solicitud.getSituacion())) {
            Long idEstudiante = solicitud.getPerfilEstudiante().getIdPerfilEstudiante();
            List<SolicitudAlquilerEntity> solicitudesVigentes =
                    solicitudAlquilerRepository.buscarSolicitudesVigentes(idEstudiante, idPropiedad);

            if (!solicitudesVigentes.isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Ya hay una solicitud vigente para esta vivienda.");
            }
        }
    }

    private SolicitudAlquilerEntity bloquearSolicitud(Long identificadorSolicitud) {

        Optional<SolicitudAlquilerEntity> solicitudEncontrada = solicitudAlquilerRepository.bloquearPorId(identificadorSolicitud);

        if (solicitudEncontrada.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return solicitudEncontrada.get();
    }

    private void verificarArrendador(SolicitudAlquilerEntity solicitud, Long cuenta) {

        UsuarioEntity propietario = obtenerArrendador(solicitud);

        if (propietario == null || !cuenta.equals(propietario.getIdUsuario())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    private ConversacionDto crearConversacionDto(SolicitudAlquilerEntity solicitud, Long cuenta) {

        UsuarioEntity propietario = obtenerArrendador(solicitud);
        UsuarioEntity estudiante = solicitud.getPerfilEstudiante().getUsuario();
        boolean esArrendador = cuenta.equals(propietario.getIdUsuario());
        UsuarioEntity contacto;

        if (esArrendador) {
            contacto = estudiante;
        } else {
            contacto = propietario;
        }
        String nombreContacto = obtenerNombreCompleto(contacto);
        PropiedadEntity vivienda = solicitud.getPropiedad();
        Long identificadorSolicitud = solicitud.getIdSolicitudAlquiler();
        String estadoReserva = solicitud.getReserva();
        boolean resenaPersonalRegistrada = false;
        boolean resenaViviendaRegistrada = false;

        if ("FINALIZADA".equals(estadoReserva)) {
            resenaPersonalRegistrada = resenaRegistrada(identificadorSolicitud, cuenta, false);

            if (!esArrendador) {
                resenaViviendaRegistrada = resenaRegistrada(identificadorSolicitud, cuenta, true);
            }
        }
        boolean reservaSolicitadaPorLaCuenta = false;

        if ("PENDIENTE".equals(estadoReserva)) {
            reservaSolicitadaPorLaCuenta = esArrendador == solicitud.isReservaIniciadaPorArrendador();
        }

        return new ConversacionDto(identificadorSolicitud, vivienda.getIdPropiedad(), vivienda.getTitulo(),
                vivienda.getDistrito(), nombreContacto, solicitud.getSituacion(), esArrendador, estadoReserva,
                solicitud.getReservaFinalizadaEn(), resenaPersonalRegistrada, resenaViviendaRegistrada,
                reservaSolicitadaPorLaCuenta);
    }

    private boolean resenaRegistrada(Long identificadorSolicitud, Long identificadorAutor, boolean esVivienda) {

        if (esVivienda) {
            return resenaRepository.existeResenaDePropiedad(identificadorSolicitud, identificadorAutor);
        }

        return resenaRepository.existeResenaDeUsuario(identificadorSolicitud, identificadorAutor);
    }

    private String obtenerNombreCompleto(UsuarioEntity usuario) {

        String nombre = usuario.getNombre();

        if (nombre == null) {
            nombre = "";
        }
        String apellido = usuario.getApellido();

        if (apellido == null) {
            apellido = "";
        }

        return (nombre + " " + apellido).strip();
    }

    private void verificarSesion(Long cuenta, HttpServletRequest peticion) {

        HttpSession sesion = peticion.getSession(false);

        if (sesion == null || !cuenta.equals(sesion.getAttribute(UsuarioController.USUARIO_EN_SESION))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }

    private SolicitudAlquilerEntity buscarSolicitud(Long identificadorSolicitud) {

        Optional<SolicitudAlquilerEntity> solicitudEncontrada = solicitudAlquilerRepository.findById(identificadorSolicitud);

        if (solicitudEncontrada.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return solicitudEncontrada.get();
    }

    private UsuarioEntity verificarParticipante(SolicitudAlquilerEntity solicitud, Long cuenta) {

        UsuarioEntity estudiante = solicitud.getPerfilEstudiante().getUsuario();
        UsuarioEntity arrendador = obtenerArrendador(solicitud);

        if (arrendador != null) {
            if (cuenta.equals(estudiante.getIdUsuario())) {
                return estudiante;
            }

            if (cuenta.equals(arrendador.getIdUsuario())) {
                return arrendador;
            }
        }

        throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    private UsuarioEntity obtenerArrendador(SolicitudAlquilerEntity solicitud) {

        PerfilArrendadorEntity perfil = solicitud.getPropiedad().getPerfilArrendador();

        if (perfil == null) {
            return null;
        }

        return perfil.getUsuario();
    }

    private MensajeDto crearMensajeDto(MensajeAlquilerEntity mensaje, Long cuenta) {

        Long identificadorRemitente = mensaje.getRemitente().getIdUsuario();
        boolean mensajePropio = cuenta.equals(identificadorRemitente);

        return new MensajeDto(mensaje.getIdMensaje(), mensajePropio, mensaje.getTexto(), mensaje.getFecha());
    }
}
