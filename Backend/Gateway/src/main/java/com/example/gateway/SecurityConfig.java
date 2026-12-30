
package com.example.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

// La Gateway est un "OAuth2 Resource Server" : elle verifie le jeton emis par Keycloak
// (signature, emetteur, expiration) avant de transmettre la requete au microservice.
// Pas de jeton valide -> 401 ; jeton valide mais mauvais role -> 403.
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity serverHttpSecurity) {
        return serverHttpSecurity.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        // Acces public : Eureka, Swagger et monitoring Prometheus
                        .pathMatchers("/eureka/**").permitAll()
                        .pathMatchers("/actuator/prometheus", "/actuator/health").permitAll()
                        .pathMatchers("/swagger-ui.html", "/swagger-ui/**", "/webjars/**",
                                "/v3/api-docs/**", "/*/v3/api-docs").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/attestations/controle/*").permitAll()

                        // Reserve a l'ADMIN
                        .pathMatchers("/api/outbox/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.PATCH, "/api/attestations/*/revoquer").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/regles/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/regles/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/api/regles/**",
                                "/api/sessions/**", "/api/enregistrements/**").hasRole("ADMIN")

                        // Reserve au FORMATEUR (et a l'ADMIN) : corriger, valider une note, gerer le catalogue
                        .pathMatchers(HttpMethod.PUT, "/api/sessions/*/note").hasAnyRole("FORMATEUR", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/corrections/**", "/api/parcours/**", "/api/sujets/**")
                        .hasAnyRole("FORMATEUR", "ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/corrections/**", "/api/parcours/**", "/api/sujets/**")
                        .hasAnyRole("FORMATEUR", "ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/api/corrections/**", "/api/parcours/**", "/api/sujets/**")
                        .hasAnyRole("FORMATEUR", "ADMIN")

                        // Tout le reste : il suffit d'etre connecte
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(rolesKeycloak())))
                .build();
    }

    // Keycloak range les roles dans le jeton sous realm_access.roles.
    // Spring attend des autorites "ROLE_..." : on fait la traduction ici.
    private ReactiveJwtAuthenticationConverter rolesKeycloak() {
        ReactiveJwtAuthenticationConverter converter = new ReactiveJwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> Flux.fromIterable(roles(jwt))
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role)));
        return converter;
    }

    @SuppressWarnings("unchecked")
    private List<String> roles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null || realmAccess.get("roles") == null) {
            return List.of();
        }
        return (List<String>) realmAccess.get("roles");
    }
}
