package tn.esprit.speakup.certificationservice.config;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.*;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.*;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.*;
import java.util.List;

@Configuration
public class CertificationDocs {
    @Bean
    OpenApiCustomizer certificationApi() {
        return api -> {
            api.info(new Info().title("MS5 • Certification").version("1.0")
                    .description("Profil secure : jeton Keycloak requis. APPRENANT utilise son sub comme apprenantId. ADMIN gère les règles et les révocations."))
                .servers(List.of(new Server().url("/").description("Origine courante, y compris la Gateway")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
            api.getComponents().addSecuritySchemes("bearerAuth", new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"));
            api.getComponents().addSchemas("ErreurMS5", new ObjectSchema()
                    .addProperty("timestamp", new StringSchema()).addProperty("status", new IntegerSchema())
                    .addProperty("error", new StringSchema()).addProperty("message", new StringSchema()));
            api.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, op) -> {
                var responses = op.getResponses();
                String success = switch (method) {
                    case POST -> "201";
                    case DELETE -> "204";
                    default -> "200";
                };
                if (!success.equals("200") && responses.containsKey("200")) {
                    var original = responses.remove("200");
                    if (!success.equals("204")) responses.putIfAbsent(success, original);
                }
                responses.putIfAbsent(success, new ApiResponse());
                responses.get(success).description(switch (success) {
                    case "201" -> "Création réussie";
                    case "204" -> "Règle supprimée";
                    default -> "Opération réussie";
                });
                if (path.contains("/controle/")) {
                    op.setSecurity(List.of());
                    responses.addApiResponse("404", new ApiResponse().description("Code inconnu"));
                    responses.addApiResponse("410", new ApiResponse().description("Attestation révoquée"));
                    return;
                }
                if (path.endsWith("/pdf")) {
                    responses.addApiResponse("410", new ApiResponse().description("Attestation révoquée"));
                }
                responses.addApiResponse("401", new ApiResponse().description("Jeton manquant ou invalide"))
                         .addApiResponse("403", new ApiResponse().description("Rôle ou propriétaire incorrect"));
                if (path.contains("{")) responses.addApiResponse("404", new ApiResponse().description("Ressource introuvable"));
                if (op.getRequestBody() != null || path.contains("{langue}") || path.contains("{id}"))
                    error(op, "400", "Paramètre ou corps invalide");
                if (path.startsWith("/api/regles") && op.getRequestBody() != null)
                    error(op, "409", "Une règle existe déjà pour ce niveau");
                if (path.equals("/api/attestations") && method == PathItem.HttpMethod.POST) {
                    error(op, "409", "Une attestation active existe déjà pour cet apprenant, cette langue et ce niveau");
                    error(op, "422", "Niveau, règle ou épreuves insuffisantes");
                    error(op, "503", "Service des examens indisponible");
                }
            }));
        };
    }

    private static void error(Operation op, String code, String description) {
        op.getResponses().addApiResponse(code, new ApiResponse().description(description)
                .content(new Content().addMediaType("application/json",
                    new MediaType().schema(new Schema<>().$ref("#/components/schemas/ErreurMS5")))));
    }
}