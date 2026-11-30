package com.findimo.api.Config;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class FotosConfig implements WebMvcConfigurer {

    @Value("${findimo.fotos.directorio:uploads/viviendas}")
    private String directorio;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path rutaDirectorio = Path.of(directorio).toAbsolutePath().normalize();
        String ubicacion = rutaDirectorio.toUri().toString();

        if (!ubicacion.endsWith("/")) {
            ubicacion = ubicacion + "/";
        }

        registry.addResourceHandler("/imagenes/viviendas/**")
                .addResourceLocations(ubicacion);
    }
}
