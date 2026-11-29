package com.findimo.api.Repository;

import java.util.Optional;
import java.util.List;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;

import com.findimo.api.Entity.PropiedadEntity;
import org.springframework.stereotype.Repository;

@Repository
public interface PropiedadRepository extends JpaRepository<PropiedadEntity, Long> {
    @Query("""
            SELECT DISTINCT propiedad
            FROM PropiedadEntity propiedad
            LEFT JOIN FETCH propiedad.servicios
            LEFT JOIN FETCH propiedad.perfilArrendador arrendador
            LEFT JOIN FETCH arrendador.usuario
            WHERE propiedad.estado = true
            """)
    List<PropiedadEntity> listarActivas();

    @Query("""
            SELECT DISTINCT propiedad
            FROM PropiedadEntity propiedad
            LEFT JOIN FETCH propiedad.servicios
            LEFT JOIN FETCH propiedad.perfilArrendador arrendador
            LEFT JOIN FETCH arrendador.usuario
            WHERE arrendador.idPerfilArrendador = :idArrendador
            """)
    List<PropiedadEntity> listarDelArrendador(@Param("idArrendador") Long idArrendador);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT propiedad
            FROM PropiedadEntity propiedad
            WHERE propiedad.idPropiedad = :propiedad
            """)
    Optional<PropiedadEntity> bloquearPorId(@Param("propiedad") Long propiedad);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT propiedad
            FROM PropiedadEntity propiedad
            WHERE propiedad.idPropiedad = :propiedad
              AND propiedad.perfilArrendador.idPerfilArrendador = :arrendador
            """)
    Optional<PropiedadEntity> bloquearPorIdYArrendador(@Param("propiedad") Long propiedad, @Param("arrendador") Long arrendador);
}
