package com.findimo.api;

import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=none")
@Transactional
class AdministradorTests {
    @Autowired WebApplicationContext contexto;
    @Autowired JdbcClient jdbc;
    @Autowired EntityManager entidades;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
    }

    @Test
    void exigeUnaSesionAdministrativaYPermiteConsultarTodasLasSecciones() throws Exception {
        mvc.perform(get("/api/admin/resumen")).andExpect(status().isUnauthorized());

        MockHttpSession estudiante = iniciarSesion("ESTUDIANTE");
        mvc.perform(get("/api/admin/resumen").session(estudiante)).andExpect(status().isForbidden());

        MockHttpSession administrador = iniciarSesion("ADMINISTRADOR");
        for (String seccion : new String[]{"resumen", "usuarios", "propiedades", "alquileres", "resenas", "auditoria"}) {
            mvc.perform(get("/api/admin/" + seccion).session(administrador))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.filas").isArray());
        }

        mvc.perform(post("/api/usuarios/logout").session(administrador)).andExpect(status().isNoContent());
        mvc.perform(get("/api/admin/resumen")).andExpect(status().isUnauthorized());
    }

    @Test
    void impideRegistrarAdministradoresDesdeElFormularioPublico() throws Exception {
        mvc.perform(post("/api/usuarios/registro").contentType("application/json")
                .content("""
                        {"nombreRol":"ADMINISTRADOR"}
                        """)).andExpect(status().isBadRequest());
    }

    @Test
    void soloElAdministradorPuedeCambiarElEstadoYElLoginLoRespeta() throws Exception {
        MockHttpSession administrador = iniciarSesion("ADMINISTRADOR");
        MockHttpSession estudiante = iniciarSesion("ESTUDIANTE");
        var cuenta = crearCuenta("ESTUDIANTE");
        Long id = jdbc.sql("SELECT idusuario FROM findimo.tm_usuario WHERE correoelectronico = :correo")
                .param("correo", cuenta.correo()).query(Long.class).single();
        String ruta = "/api/admin/usuarios/" + id + "/estado";

        mvc.perform(patch(ruta).session(estudiante).contentType("application/json")
                .content("{\"activo\":false}")).andExpect(status().isForbidden());
        mvc.perform(patch(ruta).session(administrador).contentType("application/json")
                .content("{\"activo\":false}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/admin/usuarios").session(administrador).param("buscar", cuenta.correo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filas[0].estado").value(false));
        mvc.perform(login(cuenta)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Tu cuenta está desactivada."));
        mvc.perform(patch(ruta).session(administrador).contentType("application/json")
                .content("{\"activo\":true}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/admin/auditoria").session(administrador))
                .andExpect(jsonPath("$.filas[0].id_usuario_editar").value(administrador.getAttribute("idUsuario")))
                .andExpect(jsonPath("$.filas[0].datos_anteriores").value(org.hamcrest.Matchers.containsString("\"activo\": false")))
                .andExpect(jsonPath("$.filas[0].datos_nuevos").value(org.hamcrest.Matchers.containsString("\"activo\": true")))
                .andExpect(jsonPath("$.filas[0].datos_nuevos").value(org.hamcrest.Matchers.containsString("\"idRegistro\": " + id)))
                .andExpect(jsonPath("$.filas[1].datos_anteriores").value(org.hamcrest.Matchers.containsString("\"activo\": true")))
                .andExpect(jsonPath("$.filas[1].datos_nuevos").value(org.hamcrest.Matchers.containsString("\"activo\": false")));
        entidades.clear();
        mvc.perform(login(cuenta)).andExpect(status().isOk());

        mvc.perform(patch("/api/admin/usuarios/" + id + "/contrasena").session(administrador)
                .contentType("application/json").content("{\"contrasena\":\"222222\",\"confirmacion\":\"333333\"}"))
                .andExpect(status().isBadRequest());
        cambiarContrasena(administrador, id, "222222").andExpect(status().isNoContent());
        entidades.clear();
        mvc.perform(login(cuenta)).andExpect(status().isUnauthorized());
        mvc.perform(login(new Cuenta(cuenta.correo(), "222222"))).andExpect(status().isOk());
        mvc.perform(get("/api/admin/auditoria").session(administrador))
                .andExpect(jsonPath("$.filas[0].id_usuario_editar").value(administrador.getAttribute("idUsuario")));
    }

    @Test
    void buscaUsuariosSoloPorCorreoAntesDePaginar() throws Exception {
        MockHttpSession administrador = iniciarSesion("ADMINISTRADOR");
        var cuenta = crearCuenta("ESTUDIANTE");
        mvc.perform(get("/api/admin/usuarios").session(administrador).param("buscar", "CUENTA de pru"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.filas").isEmpty());
        mvc.perform(get("/api/admin/usuarios").session(administrador).param("buscar", cuenta.correo().substring(0, 36)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.filas.length()").value(1))
                .andExpect(jsonPath("$.filas[0].correo").value(cuenta.correo()));
    }

    @Test
    void elPanelSoloPermiteCambiarElEstadoDeUsuarios() throws Exception {
        MockHttpSession administrador = iniciarSesion("ADMINISTRADOR");
        for (String seccion : new String[]{"propiedades", "resenas"}) {
            mvc.perform(patch("/api/admin/" + seccion + "/1/estado").session(administrador)
                    .contentType("application/json").content("{\"activo\":false}"))
                    .andExpect(status().isNotFound());
        }
    }

    private void cambiarEstado(MockHttpSession administrador, String ruta, boolean activo) throws Exception {
        mvc.perform(patch(ruta).session(administrador).contentType("application/json")
                .content("{\"activo\":" + activo + "}")).andExpect(status().isNoContent());
    }

    @Test
    void losAdministradoresPuedenGestionarsePeroNoDesactivarseASiMismos() throws Exception {
        MockHttpSession administrador = iniciarSesion("ADMINISTRADOR");
        Long idAdministrador = (Long) administrador.getAttribute("idUsuario");
        String ruta = "/api/admin/administradores";
        var cuenta = new Cuenta(UUID.randomUUID() + "@example.test", "123456");
        String cuerpo = """
                {"correo":"%s","contrasena":"%s"}
                """;
        String valido = cuerpo.formatted(cuenta.correo(), cuenta.contrasena());

        mvc.perform(post(ruta).session(administrador).contentType("application/json")
                .content(cuerpo.formatted(cuenta.correo(), "12345")))
                .andExpect(status().isBadRequest());
        mvc.perform(post(ruta).session(administrador).contentType("application/json").content(valido))
                .andExpect(status().isCreated());
        mvc.perform(post(ruta).session(administrador).contentType("application/json").content(valido))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/admin/usuarios").session(administrador).param("buscar", cuenta.correo()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.filas[0].correo").value(cuenta.correo()));
        mvc.perform(get("/api/admin/auditoria").session(administrador))
                .andExpect(jsonPath("$.filas[0].id_usuario_editar").value(idAdministrador.intValue()));
        org.junit.jupiter.api.Assertions.assertEquals(1, jdbc.sql("""
                SELECT COUNT(*) FROM findimo.tt_auditoria
                WHERE idusuarioeditar = :administrador AND datosanteriores IS NULL AND datosnuevos IS NULL
                """).param("administrador", idAdministrador).query(Integer.class).single());

        Long idNuevo = jdbc.sql("SELECT idusuario FROM findimo.tm_usuario WHERE correoelectronico = :correo")
                .param("correo", cuenta.correo()).query(Long.class).single();
        MockHttpSession nuevo = (MockHttpSession) mvc.perform(login(cuenta))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nombreRol").value("ADMINISTRADOR"))
                .andReturn().getRequest().getSession(false);

        cambiarContrasena(nuevo, idNuevo, "333333").andExpect(status().isNoContent());
        cambiarContrasena(nuevo, idAdministrador, "444444").andExpect(status().isNoContent());
        String estadoPropio = "/api/admin/usuarios/" + idNuevo + "/estado";
        String estadoOtro = "/api/admin/usuarios/" + idAdministrador + "/estado";
        cambiarEstado(nuevo, estadoOtro, false);
        mvc.perform(patch(estadoPropio).session(nuevo).contentType("application/json")
                .content("{\"activo\":false}")).andExpect(status().isConflict());
        mvc.perform(patch(estadoPropio).session(administrador).contentType("application/json")
                .content("{\"activo\":false}")).andExpect(status().isForbidden());

        String correo = UUID.randomUUID() + "@example";
        String contrasenaLarga = "5".repeat(80);
        mvc.perform(post(ruta).session(nuevo).contentType("application/json")
                .content(cuerpo.formatted(correo, contrasenaLarga))).andExpect(status().isCreated());
        entidades.clear();
        mvc.perform(login(new Cuenta(correo, contrasenaLarga))).andExpect(status().isOk());
        mvc.perform(login(new Cuenta(cuenta.correo(), "333333"))).andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.ResultActions cambiarContrasena(
            MockHttpSession sesion, Long id, String clave) throws Exception {
        return mvc.perform(patch("/api/admin/usuarios/" + id + "/contrasena").session(sesion)
                .contentType("application/json")
                .content("""
                        {"contrasena":"%s","confirmacion":"%s"}
                        """.formatted(clave, clave)));
    }

    @Test
    void elUsuarioActualizaSuPropiaContrasenaDesdeLaSesion() throws Exception {
        var cuenta = crearCuenta("ESTUDIANTE");
        String ruta = "/api/usuarios/contrasena";
        String datos = "{\"contrasena\":\"7\"}";
        mvc.perform(patch(ruta).contentType("application/json").content(datos))
                .andExpect(status().isUnauthorized());

        var login = mvc.perform(login(cuenta)).andExpect(status().isOk()).andReturn();
        var sesion = (MockHttpSession) login.getRequest().getSession(false);
        mvc.perform(patch(ruta).session(sesion).contentType("application/json").content(datos))
                .andExpect(status().isNoContent());

        entidades.clear();
        mvc.perform(login(cuenta)).andExpect(status().isUnauthorized());
        mvc.perform(login(new Cuenta(cuenta.correo(), "7"))).andExpect(status().isOk());
    }

    @Test
    void elRegistroDeAmbosTiposGuardaUnHashYPermiteIngresar() throws Exception {
        for (String rol : new String[]{"ESTUDIANTE", "ARRENDADOR"}) {
            var cuenta = new Cuenta(UUID.randomUUID() + "@example.test", "clave-prueba-123");
            mvc.perform(post("/api/usuarios/registro").contentType("application/json").content("""
                    {"correoElectronico":"%s","contrasena":"%s","nombreRol":"%s","nombre":"Cuenta",
                     "apellido":"de prueba","nombreUniversidad":"UPC","cuentaBancaria":"123456789"}
                    """.formatted(cuenta.correo(), cuenta.contrasena(), rol)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.nombreRol").value(rol));
            verificarHashGuardado(cuenta);
            mvc.perform(login(cuenta)).andExpect(status().isOk());
        }
    }

    @Test
    void elPrimerLoginActualizaLaContrasenaLegada() throws Exception {
        var cuenta = crearCuenta("ESTUDIANTE");
        mvc.perform(login(cuenta)).andExpect(status().isOk());
        verificarHashGuardado(cuenta);
        entidades.clear();
        mvc.perform(login(cuenta)).andExpect(status().isOk());
    }

    private void verificarHashGuardado(Cuenta cuenta) {
        String guardada = jdbc.sql("SELECT contrasena FROM findimo.tm_usuario WHERE correoelectronico = :correo")
                .param("correo", cuenta.correo()).query(String.class).single();
        org.junit.jupiter.api.Assertions.assertTrue(guardada.startsWith("{bcrypt}"));
        org.junit.jupiter.api.Assertions.assertNotEquals(cuenta.contrasena(), guardada);
    }

    @Test
    void ambasPartesPuedenVolverASolicitarUnaReservaCanceladaORechazada() throws Exception {
        MockHttpSession estudiante = iniciarSesion("ESTUDIANTE");
        MockHttpSession arrendador = iniciarSesion("ARRENDADOR");
        Long perfilEstudiante = jdbc.sql("""
                INSERT INTO findimo.tt_perfil_estudiante (idusuario, nombreuniversidad)
                VALUES (:id, 'Universidad de prueba') RETURNING idperfilestudiante
                """).param("id", estudiante.getAttribute("idUsuario")).query(Long.class).single();
        Long perfilArrendador = jdbc.sql("""
                INSERT INTO findimo.tm_perfil_arrendador (idusuario) VALUES (:id) RETURNING idperfilarrendador
                """).param("id", arrendador.getAttribute("idUsuario")).query(Long.class).single();
        Long vivienda = jdbc.sql("""
                INSERT INTO findimo.tm_propiedad (idperfilarrendador, titulo, precio, habitaciones, direccion, distrito)
                VALUES (:perfil, 'Vivienda de prueba', 500, 1, 'Calle de prueba', 'Lima') RETURNING idpropiedad
                """).param("perfil", perfilArrendador).query(Long.class).single();
        Long solicitud = jdbc.sql("""
                INSERT INTO findimo.tt_solicitud_alquiler (idperfilestudiante, idpropiedad, estado)
                VALUES (:estudiante, :propiedad, 'CANCELADA') RETURNING idsolicitudalquiler
                """).param("estudiante", perfilEstudiante).param("propiedad", vivienda).query(Long.class).single();

        reserva(estudiante, solicitud, "PENDIENTE").andExpect(status().isOk())
                .andExpect(jsonPath("$.reservaSolicitadaPorMi").value(true));
        reserva(estudiante, solicitud, "CONFIRMADA").andExpect(status().isForbidden());
        reserva(arrendador, solicitud, "RECHAZADA").andExpect(status().isOk());
        reserva(arrendador, solicitud, "PENDIENTE").andExpect(status().isOk())
                .andExpect(jsonPath("$.reservaSolicitadaPorMi").value(true));
        reserva(arrendador, solicitud, "CONFIRMADA").andExpect(status().isForbidden());
        reserva(estudiante, solicitud, "CONFIRMADA").andExpect(status().isOk())
                .andExpect(jsonPath("$.reserva").value("CONFIRMADA"));

        String cuentaEstudiante = "/api/mensajes/cuenta/" + estudiante.getAttribute("idUsuario");
        String rutaEstudiante = cuentaEstudiante + "/" + solicitud;
        String rutaArrendador = "/api/mensajes/cuenta/" + arrendador.getAttribute("idUsuario") + "/" + solicitud;
        mvc.perform(get(cuentaEstudiante).session(estudiante)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idSolicitud").value(solicitud.intValue()));
        mvc.perform(get(rutaEstudiante).session(arrendador)).andExpect(status().isUnauthorized());
        mvc.perform(post(rutaEstudiante).session(estudiante).contentType("application/json")
                .content("{\"texto\":\"Primer mensaje\"}")).andExpect(status().isOk());
        mvc.perform(post(rutaArrendador).session(arrendador).contentType("application/json")
                .content("{\"texto\":\"Segundo mensaje\"}")).andExpect(status().isOk());
        mvc.perform(get(rutaEstudiante).session(estudiante)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].texto").value("Primer mensaje"))
                .andExpect(jsonPath("$[0].propio").value(true))
                .andExpect(jsonPath("$[1].texto").value("Segundo mensaje"))
                .andExpect(jsonPath("$[1].propio").value(false));
        mvc.perform(get(rutaArrendador + "/estudiante").session(arrendador)).andExpect(status().isOk())
                .andExpect(jsonPath("$.universidad").value("Universidad de prueba"));
        mvc.perform(put(rutaArrendador + "/finalizar-alquiler").session(arrendador)
                .contentType("application/json").content("{\"codigo\":\"LIBERAR-" + solicitud + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reserva").value("FINALIZADA"));
        mvc.perform(post(rutaEstudiante + "/resena-arrendador").session(estudiante)
                .contentType("application/json").content("{\"calificacion\":5,\"comentario\":\"Buen trato\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.resenaRegistrada").value(true));
        mvc.perform(get("/api/resenas/perfil/cuenta/" + estudiante.getAttribute("idUsuario")).session(estudiante))
                .andExpect(status().isOk()).andExpect(jsonPath("$.escritas[0].comentario").value("Buen trato"));

        String favoritos = "/api/usuarios/favoritos/cuenta/" + estudiante.getAttribute("idUsuario");
        mvc.perform(put(favoritos + "/" + vivienda).session(estudiante).param("activo", "true"))
                .andExpect(status().isNoContent());
        mvc.perform(get(favoritos).session(estudiante)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value(vivienda.intValue()));
        mvc.perform(put(favoritos + "/" + vivienda).session(estudiante).param("activo", "false"))
                .andExpect(status().isNoContent());
        mvc.perform(get(favoritos).session(estudiante)).andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    private org.springframework.test.web.servlet.ResultActions reserva(MockHttpSession sesion, Long id, String estado)
            throws Exception {
        String ruta = "/api/mensajes/cuenta/" + sesion.getAttribute("idUsuario") + "/" + id + "/reserva";
        return mvc.perform(put(ruta).session(sesion).contentType("application/json")
                .content("{\"estado\":\"" + estado + "\"}"));
    }

    @Test
    void guardaUbicacionLugaresYServiciosAlEditarUnaVivienda() throws Exception {
        MockHttpSession arrendador = iniciarSesion("ARRENDADOR");
        Long perfil = jdbc.sql("""
                INSERT INTO findimo.tm_perfil_arrendador (idusuario) VALUES (:id) RETURNING idperfilarrendador
                """).param("id", arrendador.getAttribute("idUsuario")).query(Long.class).single();
        Long vivienda = jdbc.sql("""
                INSERT INTO findimo.tm_propiedad (idperfilarrendador, titulo, precio, habitaciones, direccion, distrito, entorno)
                VALUES (:perfil, 'Vivienda de prueba', 500, 1, 'Calle de prueba', 'Lima',
                    '[{"tipo":"UNIVERSIDAD","nombre":"UPC","minutos":8}]'::jsonb) RETURNING idpropiedad
                """).param("perfil", perfil).query(Long.class).single();
        jdbc.sql("""
                INSERT INTO findimo.tt_imagen_propiedad (idpropiedad, rutaimagen)
                VALUES (:id, '/imagenes/prueba.jpg')
                """).param("id", vivienda).update();

        String datos = """
                {"titulo":"Vivienda de prueba","descripcion":"Descripción","precio":500,"habitaciones":1,
                 "area":25,"direccion":"Calle de prueba","distrito":"Lima","estado":true,
                 "latitud":-12.0464,"longitud":-77.0428,
                 "entorno":[{"tipo":"UNIVERSIDAD","nombre":"UPC","minutos":8},
                   {"tipo":"PERSONALIZADO","categoria":"Gimnasio","nombre":"Smart Fit","minutos":6},
                   {"tipo":"PERSONALIZADO","categoria":"Cine","nombre":"Cine de prueba","minutos":12}],
                 "serviciosPersonalizados":["Bicicletero"]}
                """;
        var parte = new MockMultipartFile("propiedad", "", "application/json", datos.getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart(HttpMethod.PUT, "/api/propiedades/{id}", vivienda).file(parte).session(arrendador))
                .andExpect(status().isOk()).andExpect(jsonPath("$.entorno[1].categoria").value("Gimnasio"))
                .andExpect(jsonPath("$.entorno[2].categoria").value("Cine"))
                .andExpect(jsonPath("$.latitud").value(-12.0464))
                .andExpect(jsonPath("$.longitud").value(-77.0428))
                .andExpect(jsonPath("$.serviciosPersonalizados[0]").value("Bicicletero"));

        entidades.flush();
        entidades.clear();
        String filtro = "$[?(@.idPropiedad == " + vivienda + ")]";
        mvc.perform(get("/api/propiedades"))
                .andExpect(status().isOk()).andExpect(jsonPath(filtro + ".entorno[1].minutos").value(org.hamcrest.Matchers.contains(6)))
                .andExpect(jsonPath(filtro + ".latitud").value(org.hamcrest.Matchers.contains(-12.0464)))
                .andExpect(jsonPath(filtro + ".longitud").value(org.hamcrest.Matchers.contains(-77.0428)))
                .andExpect(jsonPath(filtro + ".serviciosPersonalizados[0]").value(
                    org.hamcrest.Matchers.contains("Bicicletero")));
    }

    @Test
    void soloElDuenoPuedeDesactivarSuViviendaYSeguirViendolaEnSuListado() throws Exception {
        MockHttpSession dueno = iniciarSesion("ARRENDADOR");
        MockHttpSession otro = iniciarSesion("ARRENDADOR");
        Long perfil = jdbc.sql("""
                INSERT INTO findimo.tm_perfil_arrendador (idusuario) VALUES (:id) RETURNING idperfilarrendador
                """).param("id", dueno.getAttribute("idUsuario")).query(Long.class).single();
        jdbc.sql("INSERT INTO findimo.tm_perfil_arrendador (idusuario) VALUES (:id)")
                .param("id", otro.getAttribute("idUsuario")).update();
        Long vivienda = jdbc.sql("""
                INSERT INTO findimo.tm_propiedad (idperfilarrendador, titulo, precio, habitaciones, direccion, distrito)
                VALUES (:perfil, 'Vivienda para desactivar', 500, 1, 'Calle de prueba', 'Lima') RETURNING idpropiedad
                """).param("perfil", perfil).query(Long.class).single();

        String accion = "/api/propiedades/{id}/desactivar";
        String propias = "/api/propiedades/mis-viviendas";
        String fila = "$[?(@.idPropiedad == " + vivienda + ")]";
        mvc.perform(patch(accion, vivienda)).andExpect(status().isUnauthorized());
        mvc.perform(get(propias)).andExpect(status().isUnauthorized());
        mvc.perform(patch(accion, vivienda).session(otro)).andExpect(status().isNotFound());

        mvc.perform(patch(accion, vivienda).session(dueno)).andExpect(status().isNoContent());
        entidades.flush();
        entidades.clear();
        mvc.perform(get(propias).session(dueno)).andExpect(status().isOk())
                .andExpect(jsonPath(fila + ".estado").value(org.hamcrest.Matchers.contains(false)));
        mvc.perform(get(propias).session(otro)).andExpect(status().isOk())
                .andExpect(jsonPath(fila).isEmpty());
        mvc.perform(get("/api/propiedades")).andExpect(status().isOk())
                .andExpect(jsonPath(fila).isEmpty());
        String reactivar = "/api/propiedades/{id}/reactivar";
        mvc.perform(patch(reactivar, vivienda).session(otro)).andExpect(status().isNotFound());
        mvc.perform(patch(reactivar, vivienda).session(dueno)).andExpect(status().isNoContent());
        entidades.flush();
        entidades.clear();
        mvc.perform(get("/api/propiedades")).andExpect(status().isOk())
                .andExpect(jsonPath(fila + ".estado").value(org.hamcrest.Matchers.contains(true)));

        jdbc.sql("""
                UPDATE findimo.tm_propiedad
                SET estado = false, desactivada_por_arrendador = false
                WHERE idpropiedad = :idVivienda
                """).param("idVivienda", vivienda).update();
        entidades.clear();
        mvc.perform(patch(reactivar, vivienda).session(dueno)).andExpect(status().isConflict());
    }

    private record Cuenta(String correo, String contrasena) {}

    private MockHttpSession iniciarSesion(String rol) throws Exception {
        var resultado = mvc.perform(login(crearCuenta(rol)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nombreRol").value(rol)).andReturn();
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }

    private Cuenta crearCuenta(String rol) {
        String correo = UUID.randomUUID() + "@example.test";
        String contrasena = UUID.randomUUID().toString();
        int filas = jdbc.sql("""
                INSERT INTO findimo.tm_usuario (idrol, correoelectronico, contrasena, nombre, apellido)
                SELECT idrol, :correo, :contrasena, 'Cuenta', 'de prueba'
                FROM findimo.tm_rol WHERE nombrerol = :rol
                """).param("correo", correo).param("contrasena", contrasena).param("rol", rol).update();
        org.junit.jupiter.api.Assertions.assertEquals(1, filas, "Debe existir el rol " + rol);

        return new Cuenta(correo, contrasena);
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder login(Cuenta cuenta) {
        return post("/api/usuarios/login").contentType("application/json")
                .content("""
                        {"correoElectronico":"%s","contrasena":"%s"}
                        """.formatted(cuenta.correo(), cuenta.contrasena()));
    }
}
