package com.supermercado.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Permite que el frontend de React, servido desde otro origen
 * (por defecto http://localhost:5173, el puerto de Vite), llame a la API.
 * Sin esto, el navegador bloquea las respuestas por la política de mismo origen.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    private final String[] origenesPermitidos;

    // FRONTEND_URL admite varios orígenes separados por comas.
    // Si no se define, se usa el servidor de desarrollo de Vite.
    public CorsConfig(@Value("${FRONTEND_URL:http://localhost:5173}") String[] origenesPermitidos) {
        this.origenesPermitidos = origenesPermitidos;
    }

    @Override
    public void addCorsMappings(CorsRegistry registro) {
        registro.addMapping("/api/**")
                .allowedOrigins(origenesPermitidos)
                .allowedMethods("GET", "POST", "PUT", "DELETE")
                .allowCredentials(true);
    }
}
