package com.hsamid.bikerental.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Global security configuration for the Bike Rental application (WebFlux/Reactive).
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfiguration {

    /**
     * BCrypt password encoder with strength 12 (2^12 rounds).
     * Used for hashing user passwords before storing in events.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /**
     * Security web filter chain configuration for WebFlux.
     * Currently permits all requests for development/testing.
     *
     * @param http ServerHttpSecurity configuration (reactive)
     * @return configured SecurityWebFilterChain
     */
    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)

                // Enable CORS with the configuration source defined below
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                .authorizeExchange(exchange -> exchange
                        .anyExchange().permitAll()
                )

                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)

                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)

                .logout(ServerHttpSecurity.LogoutSpec::disable)

                .anonymous(ServerHttpSecurity.AnonymousSpec::disable)

                .build();
    }

    /**
     * CORS configuration source for reactive stack.
     * Allows frontend (localhost:3000) to make cross-origin requests.
     *
     * TODO: In production, replace with actual frontend domain(s).
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        // Allow common frontend dev server ports: 3000 (React), 5173 (Vite), 8080 (backend)
        config.setAllowedOrigins(List.of("http://localhost:3000", "http://localhost:5173", "http://localhost:8080"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        // Expose headers so frontend can read them
        config.setExposedHeaders(List.of("Location", "X-Correlation-ID", "Idempotency-Key"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

}
