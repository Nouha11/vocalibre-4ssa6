package tn.esprit.spring.objectifservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

// Le microservice verifie lui aussi le jeton de Keycloak : il reste protege
// meme si on l'appelle directement, sans passer par la Gateway.
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // API sans cookie ni session de navigateur : pas besoin de protection CSRF
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // Autoriser Swagger et Actuator
                        .requestMatchers("/actuator/**", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        // Toutes les autres requetes necessitent un token
                        .anyRequest().authenticated())
                // Verifie la signature, l'emetteur et l'expiration du jeton JWT
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
        return http.build();
    }
}
