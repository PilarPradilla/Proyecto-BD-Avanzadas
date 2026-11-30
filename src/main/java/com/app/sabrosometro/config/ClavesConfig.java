package com.app.sabrosometro.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Un único codificador BCrypt para toda la app (RNF-01).
 * BCrypt genera la sal por sí mismo: dos usuarios con la misma clave tienen hashes distintos.
 * Es compatible con los hashes de 02_datos.sql (crypt(..., gen_salt('bf'))).
 */
@Configuration
public class ClavesConfig {
    @Bean
    public BCryptPasswordEncoder codificador() {
        return new BCryptPasswordEncoder();
    }
}