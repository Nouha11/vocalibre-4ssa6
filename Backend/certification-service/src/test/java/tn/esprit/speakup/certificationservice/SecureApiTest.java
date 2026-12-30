package tn.esprit.speakup.certificationservice;

import java.net.URI;
import java.net.http.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.oauth2.jwt.*;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.profiles.active=secure", "JWT_ISSUER=http://localhost/realm", "JWT_AUDIENCE=ms5",
    "eureka.client.enabled=false", "spring.rabbitmq.listener.simple.auto-startup=false"
})
class SecureApiTest {
    @MockitoBean JwtDecoder decoder;
    @Value("${local.server.port}") int port;
    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> call(String path, String role, String body) throws Exception {
        var req = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (role != null) {
            var jwt = Jwt.withTokenValue(role).header("alg", "RS256").subject("apprenant-demo-001")
                    .claim("realm_access", Map.of("roles", List.of(role))).build();
            when(decoder.decode(role)).thenReturn(jwt);
            req.header("Authorization", "Bearer " + role);
        }
        if (body != null) req.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body));
        return http.send(req.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test void permissions() throws Exception {
        assertThat(call("/api/regles", null, null).statusCode()).isEqualTo(401);
        assertThat(call("/api/regles", "APPRENANT", "{}").statusCode()).isEqualTo(403);
        assertThat(call("/api/regles", "ADMIN", "{}").statusCode()).isEqualTo(400);
        assertThat(call("/api/niveaux/autre", "APPRENANT", null).statusCode()).isEqualTo(403);
        assertThat(call("/api/niveaux/apprenant-demo-001/FR", "APPRENANT", null).statusCode()).isEqualTo(200);
        assertThat(call("/api/attestations", "APPRENANT", "{\"apprenantId\":\"autre\",\"langue\":\"FR\"}").statusCode()).isEqualTo(403);
    }

    @Test void documentation() throws Exception {
        var response = call("/api-docs", null, null);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("bearerAuth", "ErreurMS5", "/api/attestations", "422", "503", "AttestationRequest");
    }
}