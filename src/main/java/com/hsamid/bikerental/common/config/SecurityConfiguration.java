package com.hsamid.bikerental.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;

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
            // Disable CSRF for stateless API (re-enable with proper token handling in production)
            .csrf(ServerHttpSecurity.CsrfSpec::disable)

            // Authorization rules - permit all for development
            .authorizeExchange(exchange -> exchange
                .anyExchange().permitAll()
            )

            // Disable form login (building a stateless REST API)
            .formLogin(ServerHttpSecurity.FormLoginSpec::disable)

            // Disable HTTP Basic (will use JWT tokens in production)
            .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)

            // Disable default logout
            .logout(ServerHttpSecurity.LogoutSpec::disable)

            // Disable authentication entry point
            .anonymous(ServerHttpSecurity.AnonymousSpec::disable)

            .build();
    }
}
