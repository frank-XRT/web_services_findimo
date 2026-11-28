package com.findimo.api.Config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("cloud")
public class AdminInicial implements ApplicationRunner {
    private final JdbcClient jdbc;
    public AdminInicial(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        jdbc.sql("SELECT 1 FROM pg_advisory_xact_lock(90123123)").query(Integer.class).single();
        jdbc.sql("""
                INSERT INTO findimo.tm_rol (nombrerol)
                SELECT nombre FROM (VALUES ('ESTUDIANTE'), ('ARRENDADOR'), ('ADMINISTRADOR')) AS roles(nombre)
                WHERE NOT EXISTS (SELECT 1 FROM findimo.tm_rol WHERE nombrerol = roles.nombre)
                """).update();
    }
}
