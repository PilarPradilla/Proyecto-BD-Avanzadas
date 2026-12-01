package com.app.sabrosometro.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Conecta el interceptor de seguridad solo a las rutas de la API (no a páginas ni estáticos). */
@Configuration
public class SeguridadConfig implements WebMvcConfigurer {

    private final SeguridadInterceptor interceptor;

    public SeguridadConfig(SeguridadInterceptor interceptor) {
        this.interceptor = interceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor).addPathPatterns(
                "/usuarios/**", "/restaurantes/**", "/restaurantes-con-menu/**",
                "/platos/**", "/ocasion/**", "/comentario/**",
                "/calificacion-restaurante/**", "/calificacion-plato/**",
                "/favorito/**", "/api/**", "/historial-precio/**",
                "/resenas/**", "/votos-ocasion/**", "/dueno/**", "/reportes/**", "/admin/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/img/usuarios/**")
                .addResourceLocations("file:src/main/resources/static/img/usuarios/")
                .setCachePeriod(0);
        // Fotos de restaurantes: las nuevas se ven sin reiniciar (carpeta en disco, no en target/classes)
        registry.addResourceHandler("/img/restaurantes/**")
                .addResourceLocations("file:src/main/resources/static/img/restaurantes/")
                .setCachePeriod(0);
    }
}