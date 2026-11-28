package com.findimo.api.Repository;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.findimo.api.Entity.SolicitudAlquilerEntity;

@Repository
public interface SolicitudAlquilerRepository
        extends JpaRepository<SolicitudAlquilerEntity, Long> {

    @Query("""
            SELECT CASE WHEN COUNT(solicitud) > 0 THEN true ELSE false END
            FROM SolicitudAlquilerEntity solicitud
            WHERE solicitud.propiedad.idPropiedad = :idPropiedad
              AND solicitud.estado = :estado
            """)
    boolean existeReserva(@Param("idPropiedad") Long idPropiedad, @Param("estado") String estado);

    @Query("""
            SELECT solicitud.propiedad.idPropiedad
            FROM SolicitudAlquilerEntity solicitud
            WHERE solicitud.estado = :estado
            """)
    List<Long> idsPropiedadesPorReserva(@Param("estado") String estado);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT solicitud
            FROM SolicitudAlquilerEntity solicitud
            WHERE solicitud.idSolicitudAlquiler = :idSolicitudAlquiler
            """)
    Optional<SolicitudAlquilerEntity> bloquearPorId(@Param("idSolicitudAlquiler") Long idSolicitudAlquiler);

    @Query("""
            SELECT solicitud
            FROM SolicitudAlquilerEntity solicitud
            WHERE solicitud.perfilEstudiante.idPerfilEstudiante = :estudiante
              AND solicitud.propiedad.idPropiedad = :propiedad
              AND solicitud.estado NOT IN ('CANCELADA', 'FINALIZADA')
            ORDER BY solicitud.idSolicitudAlquiler
            """)
    List<SolicitudAlquilerEntity> buscarSolicitudesVigentes(@Param("estudiante") Long estudiante,
            @Param("propiedad") Long propiedad);

    @Query("""
            SELECT solicitud
            FROM SolicitudAlquilerEntity solicitud
            JOIN FETCH solicitud.perfilEstudiante perfilEstudiante
            JOIN FETCH perfilEstudiante.usuario estudiante
            JOIN FETCH solicitud.propiedad propiedad
            JOIN FETCH propiedad.perfilArrendador perfilArrendador
            JOIN FETCH perfilArrendador.usuario arrendador
            WHERE estudiante.idUsuario = :cuenta
              OR arrendador.idUsuario = :cuenta
            ORDER BY solicitud.idSolicitudAlquiler DESC
            """)
    List<SolicitudAlquilerEntity> listarConversaciones(@Param("cuenta") Long cuenta);

}
