package com.findimo.api.Repository;

import java.util.List;
import java.util.Map;

import com.findimo.api.Entity.UsuarioEntity;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface AdministradorRepository extends Repository<UsuarioEntity, Long> {

    // Totales del resumen
    @Query(value = "SELECT COUNT(*) FROM findimo.tt_perfil_estudiante", nativeQuery = true)
    Long contarEstudiantes();

    @Query(value = "SELECT COUNT(*) FROM findimo.tm_perfil_arrendador", nativeQuery = true)
    Long contarArrendadores();

    @Query(value = "SELECT COUNT(*) FROM findimo.tm_propiedad", nativeQuery = true)
    Long contarPropiedades();

    @Query(value = "SELECT COUNT(*) FROM findimo.tt_solicitud_alquiler", nativeQuery = true)
    Long contarSolicitudes();

    // Listar usuarios
    @Query(value = """
            SELECT u.idusuario AS id,
                   u.nombre || ' ' || u.apellido AS nombre,
                   u.correoelectronico AS correo,
                   r.nombrerol AS rol,
                   CASE
                       WHEN u.estado = true THEN 'Activa'
                       ELSE 'Inactiva'
                   END AS estado
            FROM findimo.tm_usuario u
            INNER JOIN findimo.tm_rol r ON u.idrol = r.idrol
            WHERE (:soloAdministradores = false OR r.nombrerol = 'ADMINISTRADOR')
            ORDER BY u.idusuario DESC
            LIMIT :limite
            OFFSET :desplazamiento
            """, nativeQuery = true)
    List<Map<String, Object>> listarUsuarios(
            @Param("soloAdministradores") boolean soloAdministradores,
            @Param("limite") int limite,
            @Param("desplazamiento") long desplazamiento);

    // Buscar usuarios por nombre, correo o ID
    @Query(value = """
            SELECT u.idusuario AS id,
                   u.nombre || ' ' || u.apellido AS nombre,
                   u.correoelectronico AS correo,
                   r.nombrerol AS rol,
                   CASE
                       WHEN u.estado = true THEN 'Activa'
                       ELSE 'Inactiva'
                   END AS estado
            FROM findimo.tm_usuario u
            INNER JOIN findimo.tm_rol r ON u.idrol = r.idrol
            WHERE (:soloAdministradores = false OR r.nombrerol = 'ADMINISTRADOR')
              AND (
                  POSITION(LOWER(:buscar) IN LOWER(u.nombre || ' ' || u.apellido)) > 0
                  OR POSITION(LOWER(:buscar) IN LOWER(u.correoelectronico)) > 0
                  OR CAST(u.idusuario AS TEXT) = :buscar
              )
            ORDER BY (CAST(u.idusuario AS TEXT) = :buscar) DESC,
                     u.idusuario DESC
            LIMIT :limite
            OFFSET :desplazamiento
            """, nativeQuery = true)
    List<Map<String, Object>> buscarUsuarios(
            @Param("soloAdministradores") boolean soloAdministradores,
            @Param("buscar") String buscar,
            @Param("limite") int limite,
            @Param("desplazamiento") long desplazamiento);

    // Una propiedad retirada tiene prioridad sobre una reserva confirmada.
    @Query(value = """
            SELECT propiedad.idpropiedad AS id,
                   propiedad.titulo,
                   propiedad.distrito,
                   propiedad.precio,
                   CASE
                       WHEN NOT propiedad.estado THEN 'Retirada'
                       WHEN EXISTS (
                           SELECT 1
                           FROM findimo.tt_solicitud_alquiler solicitud
                           WHERE solicitud.idpropiedad = propiedad.idpropiedad
                             AND solicitud.estado = 'CONFIRMADA'
                       ) THEN 'Reservada'
                       ELSE 'Disponible'
                   END AS estado
            FROM findimo.tm_propiedad propiedad
            ORDER BY propiedad.idpropiedad DESC
            LIMIT :limite
            OFFSET :desplazamiento
            """, nativeQuery = true)
    List<Map<String, Object>> listarPropiedades(@Param("limite") int limite,
            @Param("desplazamiento") long desplazamiento);

    // Cada solicitud muestra la vivienda y el nombre del estudiante.
    @Query(value = """
            SELECT solicitud.idsolicitudalquiler AS id,
                   propiedad.titulo,
                   concat_ws(' ', estudiante.nombre, estudiante.apellido) AS estudiante,
                   solicitud.estado,
                   solicitud.fechacreacion AS fecha
            FROM findimo.tt_solicitud_alquiler solicitud
            JOIN findimo.tm_propiedad propiedad
              ON propiedad.idpropiedad = solicitud.idpropiedad
            JOIN findimo.tt_perfil_estudiante perfil
              ON perfil.idperfilestudiante = solicitud.idperfilestudiante
            JOIN findimo.tm_usuario estudiante
              ON estudiante.idusuario = perfil.idusuario
            ORDER BY solicitud.idsolicitudalquiler DESC
            LIMIT :limite
            OFFSET :desplazamiento
            """, nativeQuery = true)
    List<Map<String, Object>> listarAlquileres(@Param("limite") int limite,
            @Param("desplazamiento") long desplazamiento);

    // Una reseña puede dirigirse a una persona o a una vivienda.
    @Query(value = """
            SELECT resena.idresena AS id,
                   concat_ws(' ', autor.nombre, autor.apellido) AS autor,
                   COALESCE(
                       NULLIF(concat_ws(' ', destinatario.nombre, destinatario.apellido), ''),
                       propiedad.titulo
                   ) AS destino,
                   resena.calificacion,
                   resena.comentario,
                   CASE WHEN resena.estado THEN 'Visible' ELSE 'Oculta' END AS estado
            FROM findimo.tt_resena resena
            JOIN findimo.tm_usuario autor
              ON autor.idusuario = resena.idusuarioautor
            LEFT JOIN findimo.tm_usuario destinatario
              ON destinatario.idusuario = resena.idusuarioobjetivo
            LEFT JOIN findimo.tm_propiedad propiedad
              ON propiedad.idpropiedad = resena.idpropiedad
            ORDER BY resena.idresena DESC
            LIMIT :limite
            OFFSET :desplazamiento
            """, nativeQuery = true)
    List<Map<String, Object>> listarResenas(
            @Param("limite") int limite,
            @Param("desplazamiento") long desplazamiento);
}
