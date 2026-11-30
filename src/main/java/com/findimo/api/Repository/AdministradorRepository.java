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

    // Buscar usuarios por correo
    @Query(value = """
            SELECT usuario.idusuario AS id,
                   usuario.nombre || ' ' || usuario.apellido AS nombre,
                   usuario.correoelectronico AS correo,
                   rol.nombrerol AS rol,
                   usuario.estado
            FROM findimo.tm_usuario usuario
            INNER JOIN findimo.tm_rol rol ON usuario.idrol = rol.idrol
            WHERE POSITION(LOWER(:buscar) IN LOWER(usuario.correoelectronico)) > 0
            ORDER BY usuario.idusuario DESC
            LIMIT :limite
            OFFSET :desplazamiento
            """, nativeQuery = true)
    List<Map<String, Object>> buscarUsuariosPorCorreo(
            @Param("buscar") String buscar,
            @Param("limite") int limite,
            @Param("desplazamiento") long desplazamiento);

    @Query(value = """
            SELECT idpropiedad AS id, titulo, distrito, precio, estado
            FROM findimo.tm_propiedad
            ORDER BY idpropiedad DESC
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

    @Query(value = """
            SELECT concat_ws(' ', autor.nombre, autor.apellido) AS nombre,
                   resena.comentario, resena.calificacion, resena.estado
            FROM findimo.tt_resena resena
            LEFT JOIN findimo.tm_usuario autor ON autor.idusuario = resena.idusuarioautor
            ORDER BY resena.idresena DESC
            LIMIT :limite
            OFFSET :desplazamiento
            """, nativeQuery = true)
    List<Map<String, Object>> listarResenas(
            @Param("limite") int limite,
            @Param("desplazamiento") long desplazamiento);
}
