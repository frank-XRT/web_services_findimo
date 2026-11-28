package com.findimo.api.Repository;

import java.util.List;
import java.util.Map;

import com.findimo.api.Entity.AuditoriaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditoriaRepository extends JpaRepository<AuditoriaEntity, Long> {

    @Query(value = """
            SELECT idauditoria AS id,
                   fecharegistro AS fecha,
                   idusuarioeditar AS id_usuario_editar,
                   CASE
                       WHEN datosnuevos ->> 'accion' = 'cambiar_contrasena' THEN 'Contraseña cambiada'
                       WHEN datosnuevos ->> 'accion' = 'crear_administrador' THEN 'Administrador creado'
                       WHEN jsonb_exists(datosnuevos, 'nombreRol') THEN 'Registro de cuenta'
                       WHEN idusuarioeliminar IS NOT NULL THEN 'Eliminación'
                       WHEN jsonb_exists(datosnuevos, 'activo') THEN 'Cambio de estado'
                       WHEN idusuarioeditar IS NOT NULL THEN 'Edición'
                       ELSE 'Evento registrado'
                   END AS evento,
                   datosnuevos ->> 'seccion' AS seccion,
                   COALESCE(datosnuevos ->> 'idRegistro', datosnuevos ->> 'idUsuario') AS id_registro,
                   datosanteriores ->> 'activo' AS estado_anterior,
                   datosnuevos ->> 'activo' AS estado_nuevo
            FROM findimo.tt_auditoria
            ORDER BY idauditoria DESC
            LIMIT :limite
            OFFSET :desplazamiento
            """, nativeQuery = true)
    List<Map<String, Object>> listarHistorial(
            @Param("limite") int limite,
            @Param("desplazamiento") long desplazamiento);
}