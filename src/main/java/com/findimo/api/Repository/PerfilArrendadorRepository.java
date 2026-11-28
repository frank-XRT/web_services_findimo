package com.findimo.api.Repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.findimo.api.Entity.PerfilArrendadorEntity;
import org.springframework.stereotype.Repository;

@Repository
public interface PerfilArrendadorRepository extends JpaRepository<PerfilArrendadorEntity, Long> {
    @Query("""
            SELECT perfil
            FROM PerfilArrendadorEntity perfil
            WHERE perfil.usuario.idUsuario = :idUsuario
            """)
    Optional<PerfilArrendadorEntity> buscarPorUsuario(@Param("idUsuario") Long idUsuario);
}
