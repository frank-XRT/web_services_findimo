package com.findimo.api.Repository;

import java.util.List;

import com.findimo.api.Entity.ServicioEntity;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface CatalogoPropiedadRepository extends Repository<ServicioEntity, Integer> {

    interface Opcion {
        Integer getId();
        String getNombre();
    }

    @Query(value = """
            SELECT idtipopropiedad AS id,
                   nombre
            FROM findimo.tm_tipo_propiedad
            WHERE estado = true
            ORDER BY idtipopropiedad
            """, nativeQuery = true)
    List<Opcion> listarTipos();

    @Query(value = """
            SELECT idservicio AS id,
                   nombreservicio AS nombre
            FROM findimo.tm_servicio
            WHERE estado = true
            ORDER BY nombreservicio, idservicio
            """, nativeQuery = true)
    List<Opcion> listarServicios();
}
