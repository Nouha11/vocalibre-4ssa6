package tn.esprit.spring.recordingservice.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

// Ajoute le bouton "Authorize" dans Swagger : on y colle le jeton obtenu aupres de Keycloak.
// servers = "/" : depuis le Swagger de la Gateway, les essais passent par la Gateway.
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Vocalibre - recording-service (MS3)", version = "1.0", description = "Enregistrements audio et consentements"),
        servers = @Server(url = "/"),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
