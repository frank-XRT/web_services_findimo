package com.findimo.api.Repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.findimo.api.Entity.ResenaEntity;

@Repository
public interface ResenaRepository extends JpaRepository<ResenaEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT resena
            FROM ResenaEntity resena
            WHERE resena.idResena = :idResena
            """)
    Optional<ResenaEntity> bloquearPorId(@Param("idResena") Long idResena);

    @Query("""
            SELECT CASE WHEN COUNT(resena) > 0 THEN true ELSE false END
            FROM ResenaEntity resena
            WHERE resena.solicitudAlquiler.idSolicitudAlquiler = :idSolicitud
              AND resena.usuarioAutor.idUsuario = :idAutor
              AND resena.usuarioObjetivo IS NULL
            """)
    boolean existeResenaDePropiedad(@Param("idSolicitud") Long idSolicitud, @Param("idAutor") Long idAutor);

    @Query("""
            SELECT CASE WHEN COUNT(resena) > 0 THEN true ELSE false END
            FROM ResenaEntity resena
            WHERE resena.solicitudAlquiler.idSolicitudAlquiler = :idSolicitud
              AND resena.usuarioAutor.idUsuario = :idAutor
              AND resena.usuarioObjetivo IS NOT NULL
            """)
    boolean existeResenaDeUsuario(@Param("idSolicitud") Long idSolicitud, @Param("idAutor") Long idAutor);

    interface ValoracionPropiedad {
        Long getIdPropiedad();
        Double getCalificacion();
        Long getTotalResenas();
    }

    @Query("""
            SELECT resena.propiedad.idPropiedad AS idPropiedad,
                   AVG(resena.calificacion) AS calificacion,
                   COUNT(resena) AS totalResenas
            FROM ResenaEntity resena
            WHERE resena.estado = true
              AND resena.propiedad IS NOT NULL
              AND resena.usuarioObjetivo IS NULL
            GROUP BY resena.propiedad.idPropiedad
            """)
    List<ValoracionPropiedad> resumirResenasPorPropiedad();

    @Query("""
            SELECT resena
            FROM ResenaEntity resena
            WHERE resena.propiedad.idPropiedad = :idPropiedad
              AND resena.usuarioObjetivo IS NULL
              AND resena.estado = true
            ORDER BY resena.idResena DESC
            """)
    List<ResenaEntity> listarDePropiedad(@Param("idPropiedad") Long idPropiedad);

    @Query("""
            SELECT resena
            FROM ResenaEntity resena
            WHERE resena.estado = true
              AND resena.usuarioObjetivo.idUsuario = :idUsuario
              AND resena.propiedad.perfilArrendador.usuario.idUsuario = :idUsuario
            ORDER BY resena.idResena DESC
            """)
    List<ResenaEntity> listarResenasDelArrendador(@Param("idUsuario") Long idUsuario);

    @Query("""
            SELECT resena
            FROM ResenaEntity resena
            WHERE resena.usuarioObjetivo.idUsuario = :idUsuario
              AND resena.estado = true
            ORDER BY resena.idResena DESC
            """)
    List<ResenaEntity> listarRecibidas(@Param("idUsuario") Long idUsuario);

    @Query("""
            SELECT resena
            FROM ResenaEntity resena
            WHERE resena.usuarioObjetivo.idUsuario = :idUsuario
              AND resena.estado = true
            ORDER BY resena.idResena DESC
            LIMIT 10
            """)
    List<ResenaEntity> listarRecibidasRecientes(@Param("idUsuario") Long idUsuario);

    @Query("""
            SELECT resena
            FROM ResenaEntity resena
            WHERE resena.usuarioAutor.idUsuario = :idUsuario
              AND resena.estado = true
            ORDER BY resena.idResena DESC
            """)
    List<ResenaEntity> listarEscritas(@Param("idUsuario") Long idUsuario);
}
