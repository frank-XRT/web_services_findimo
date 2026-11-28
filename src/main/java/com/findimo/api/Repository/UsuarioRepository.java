package com.findimo.api.Repository;

import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import com.findimo.api.Entity.UsuarioEntity;
import org.springframework.stereotype.Repository;

@Repository
public interface UsuarioRepository extends JpaRepository<UsuarioEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT usuario
            FROM UsuarioEntity usuario
            WHERE usuario.idUsuario = :idUsuario
            """)
    Optional<UsuarioEntity> bloquearPorId(@Param("idUsuario") Long idUsuario);

    @Modifying
    @Query("""
            UPDATE UsuarioEntity usuario
            SET usuario.contrasena = :clave
            WHERE usuario.idUsuario = :id
              AND usuario.estado = true
            """)
    int actualizarContrasenaActiva(@Param("id") Long id, @Param("clave") String clave);

    @Modifying
    @Query("""
            UPDATE UsuarioEntity usuario
            SET usuario.contrasena = :nueva
            WHERE usuario.idUsuario = :id
              AND usuario.estado = true
              AND usuario.contrasena = :anterior
            """)
    int migrarContrasenaAnterior(@Param("id") Long id, @Param("anterior") String anterior,
            @Param("nueva") String nueva);

    @Query("""
            SELECT usuario
            FROM UsuarioEntity usuario
            LEFT JOIN FETCH usuario.rol
            WHERE usuario.correoElectronico = :correoElectronico
              OR (usuario.correoElectronico IS NULL AND :correoElectronico IS NULL)
            """)
    Optional<UsuarioEntity> buscarPorCorreo(@Param("correoElectronico") String correoElectronico);

    // Evita registrar el mismo correo en dos transacciones simultáneas.
    @Query(value = """
            SELECT 1
            FROM pg_advisory_xact_lock(hashtextextended(lower(trim(:correo)), 0))
            """, nativeQuery = true)
    int bloquearCorreo(@Param("correo") String correo);

    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM findimo.tm_usuario
                WHERE lower(trim(correoelectronico)) = lower(trim(:correo))
            )
            """, nativeQuery = true)
    boolean correoRegistrado(@Param("correo") String correo);
}
