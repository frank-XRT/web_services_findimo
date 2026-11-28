package com.findimo.api.Repository;

import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.findimo.api.Entity.PerfilEstudianteEntity;
import org.springframework.stereotype.Repository;

@Repository
public interface PerfilEstudianteRepository extends JpaRepository<PerfilEstudianteEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT perfil
            FROM PerfilEstudianteEntity perfil
            WHERE perfil.idPerfilEstudiante = :idPerfilEstudiante
            """)
    Optional<PerfilEstudianteEntity> bloquearPorId(@Param("idPerfilEstudiante") Long idPerfilEstudiante);

    @Query("""
            SELECT CASE WHEN COUNT(perfil) > 0 THEN true ELSE false END
            FROM PerfilEstudianteEntity perfil
            WHERE perfil.idPerfilEstudiante = :idPerfilEstudiante
              AND perfil.usuario.idUsuario = :idUsuario
            """)
    boolean perteneceAlUsuario(@Param("idPerfilEstudiante") Long idPerfilEstudiante, @Param("idUsuario") Long idUsuario);

    @Query("""
            SELECT perfil
            FROM PerfilEstudianteEntity perfil
            WHERE perfil.usuario.idUsuario = :idUsuario
            """)
    Optional<PerfilEstudianteEntity> buscarPorUsuario(@Param("idUsuario") Long idUsuario);
}
