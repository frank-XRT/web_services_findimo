package com.findimo.api.Repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.findimo.api.Entity.ServicioEntity;

public interface ServicioRepository extends JpaRepository<ServicioEntity, Integer> {
}
