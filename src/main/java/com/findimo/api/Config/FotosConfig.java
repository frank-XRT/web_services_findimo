package com.findimo.api.Config;

import com.findimo.api.Service.AlmacenFotosService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class FotosConfig implements WebMvcConfigurer {
    private final AlmacenFotosService fotos;

    public FotosConfig(AlmacenFotosService fotos) {
        this.fotos = fotos;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String ubicacion = fotos.getDirectorio().toUri().toString();
        registry.addResourceHandler(AlmacenFotosService.RUTA_WEB + "**")
                .addResourceLocations(ubicacion.endsWith("/") ? ubicacion : ubicacion + "/");
    }
}
