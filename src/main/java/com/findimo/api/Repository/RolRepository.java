package com.findimo.api.Repository;

import com.findimo.api.Entity.RolEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface RolRepository extends JpaRepository<RolEntity, Integer> {
    @Query("""
            SELECT rol
            FROM RolEntity rol
            WHERE rol.nombreRol = :nombreRol
            """)
    RolEntity buscarPorNombre(@Param("nombreRol") String nombreRol);

    // Mantiene bloqueada la fila del rol hasta que termine la transacción.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT rol
            FROM RolEntity rol
            WHERE rol.nombreRol = :nombreRol
            """)
    RolEntity bloquearPorNombre(@Param("nombreRol") String nombreRol);
}
