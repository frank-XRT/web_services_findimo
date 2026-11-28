package com.findimo.api.Repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.findimo.api.Entity.ImagenPropiedadEntity;

@Repository
public interface ImagenPropiedadRepository extends JpaRepository<ImagenPropiedadEntity, Long> {
    @Query("""
            SELECT imagen
            FROM ImagenPropiedadEntity imagen
            WHERE imagen.estado = true
            ORDER BY imagen.principal DESC, imagen.idImagenPropiedad ASC
            """)
    List<ImagenPropiedadEntity> listarActivasOrdenadas();

    @Query("""
            SELECT imagen
            FROM ImagenPropiedadEntity imagen
            WHERE imagen.propiedad.idPropiedad = :idPropiedad
            """)
    List<ImagenPropiedadEntity> listarPorPropiedad(@Param("idPropiedad") Long idPropiedad);

    @Query("""
            SELECT imagen
            FROM ImagenPropiedadEntity imagen
            WHERE imagen.propiedad.idPropiedad = :idPropiedad
              AND imagen.estado = true
            """)
    List<ImagenPropiedadEntity> listarActivasPorPropiedad(@Param("idPropiedad") Long idPropiedad);

    @Query("""
            SELECT imagen
            FROM ImagenPropiedadEntity imagen
            WHERE imagen.propiedad.idPropiedad = :idPropiedad
              AND imagen.estado = true
            ORDER BY imagen.principal DESC, imagen.idImagenPropiedad ASC
            """)
    List<ImagenPropiedadEntity> listarActivasOrdenadasPorPropiedad(@Param("idPropiedad") Long idPropiedad);
}
