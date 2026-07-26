package com.glutenfreemap.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
class SecurityConfig {
    @Bean
    SecurityWebFilterChain security(ServerHttpSecurity http) {
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable).authorizeExchange(exchange -> exchange
                .pathMatchers("/api/public/**", "/actuator/**").permitAll()
                .pathMatchers("/api/internal/**").denyAll()
                .pathMatchers("/api/review/**").hasAnyRole("ADMIN", "REVIEWER")
                .anyExchange().authenticated()).oauth2ResourceServer(oauth -> oauth.jwt()).build();
    }
}
