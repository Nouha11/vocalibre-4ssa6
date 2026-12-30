package tn.esprit.speakup.certificationservice.config;

import java.util.*;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.authorization.AuthorizationDecision;

@Configuration
public class ApiSecurity {
    @Bean
    @Profile("!secure")
    SecurityFilterChain local(HttpSecurity http) throws Exception {
        return http.csrf(c -> c.disable()).headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .authorizeHttpRequests(a -> a.anyRequest().permitAll()).build();
    }

    @Bean
    @Profile("secure")
    SecurityFilterChain secured(HttpSecurity http) throws Exception {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String,Object> realm = jwt.getClaimAsMap("realm_access");
            if (realm == null || !(realm.get("roles") instanceof List<?> roles)) return List.of();
            return roles.stream().filter(r -> "ADMIN".equals(r) || "APPRENANT".equals(r))
                    .map(r -> (org.springframework.security.core.GrantedAuthority)
                            new SimpleGrantedAuthority("ROLE_" + r)).toList();
        });
        return http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter)))
                .authorizeHttpRequests(a -> a
                    .requestMatchers(
    "/api-docs/**",
    "/swagger-ui/**",
    "/swagger-ui.html",
    "/actuator/health",
    "/actuator/prometheus"
).permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/niveaux/{id}", "/api/niveaux/{id}/{langue}",
                            "/api/attestations/apprenant/{id}")
                    .access((auth, context) -> new AuthorizationDecision(auth.get().getAuthorities().stream()
                            .anyMatch(role -> role.getAuthority().equals("ROLE_ADMIN") ||
                                (role.getAuthority().equals("ROLE_APPRENANT") &&
                                auth.get().getName().equals(context.getVariables().get("id"))))))
                    .requestMatchers(HttpMethod.GET, "/api/attestations/controle/*").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/attestations/*/pdf", "/api/regles", "/api/attestations/verifier/**").hasAnyRole("ADMIN","APPRENANT")
                    .requestMatchers(HttpMethod.POST, "/api/attestations").hasAnyRole("ADMIN","APPRENANT")
                    .requestMatchers("/api/regles/**", "/api/attestations/*/revoquer", "/actuator/**").hasRole("ADMIN")
                    .anyRequest().denyAll()).build();
    }
}