package com.findimo.api.Repository;

import java.util.Optional;
import java.util.UUID;

import com.findimo.api.Entity.FotoEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface FotoRepository extends Repository<FotoEntity, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO findimo.tt_foto_binaria (id, tipo, contenido)
            VALUES (:id, :tipo, :contenido)
            """, nativeQuery = true)
    void guardar(@Param("id") UUID id, @Param("tipo") String tipo, @Param("contenido") byte[] contenido);

    @Query(value = """
            SELECT foto.*
            FROM findimo.tt_foto_binaria foto
            WHERE foto.id = :id
              AND EXISTS (
                  SELECT 1
                  FROM findimo.tt_imagen_propiedad imagen
                  JOIN findimo.tm_propiedad propiedad
                    ON propiedad.idpropiedad = imagen.idpropiedad
                  WHERE imagen.rutaimagen = :ruta
                    AND imagen.estado = true
                    AND propiedad.estado = true
              )
            """, nativeQuery = true)
    Optional<FotoEntity> buscarPublicada(@Param("id") UUID id, @Param("ruta") String ruta);
}
