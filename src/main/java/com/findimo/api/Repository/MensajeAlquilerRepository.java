package com.findimo.api.Repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.findimo.api.Entity.MensajeAlquilerEntity;

public interface MensajeAlquilerRepository extends JpaRepository<MensajeAlquilerEntity, Long> {
    @Query("""
            SELECT mensaje
            FROM MensajeAlquilerEntity mensaje
            WHERE mensaje.solicitud.idSolicitudAlquiler = :idSolicitud
            ORDER BY mensaje.idMensaje DESC
            LIMIT 100
            """)
    List<MensajeAlquilerEntity> listarRecientesPorSolicitud(@Param("idSolicitud") Long idSolicitud);
}
