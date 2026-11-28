package com.findimo.api.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.findimo.api.Entity.FavoritoEntity;
import com.findimo.api.Entity.PerfilEstudianteEntity;
import com.findimo.api.Entity.PropiedadEntity;

@Repository
public interface FavoritoRepository extends JpaRepository<FavoritoEntity, Long> {

    @Query("""
            SELECT favorito
            FROM FavoritoEntity favorito
            WHERE favorito.perfilEstudiante = :perfilEstudiante
              AND favorito.propiedad = :propiedad
            """)
    FavoritoEntity buscarPorEstudianteYPropiedad(@Param("perfilEstudiante") PerfilEstudianteEntity perfilEstudiante, @Param("propiedad") PropiedadEntity propiedad);

    @Query("""
            SELECT favorito
            FROM FavoritoEntity favorito
            WHERE favorito.perfilEstudiante = :perfilEstudiante
              AND favorito.estado = true
            """)
    List<FavoritoEntity> listarActivosPorEstudiante(@Param("perfilEstudiante") PerfilEstudianteEntity perfilEstudiante);
}
