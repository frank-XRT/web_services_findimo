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
                   CAST(datosanteriores AS text) AS datos_anteriores,
                   CAST(datosnuevos AS text) AS datos_nuevos,
                   estado
            FROM findimo.tt_auditoria
            ORDER BY idauditoria DESC
            LIMIT :limite
            OFFSET :desplazamiento
            """, nativeQuery = true)
    List<Map<String, Object>> listarHistorial(
            @Param("limite") int limite,
            @Param("desplazamiento") long desplazamiento);
}
