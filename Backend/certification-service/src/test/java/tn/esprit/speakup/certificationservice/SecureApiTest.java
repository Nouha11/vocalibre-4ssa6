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
    "spring.profiles.active=secure", "JWT_ISSUER=http://localhost/realm", "JWT_AUDIENCE=ms5", "certification.public-url=http://localhost:8089",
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

    @org.springframework.beans.factory.annotation.Autowired
    tn.esprit.speakup.certificationservice.repositories.AttestationRepository attestations;

    @Test void documentEtControle() throws Exception {
        var a = new tn.esprit.speakup.certificationservice.entities.Attestation();
        a.setApprenantId("apprenant-demo-001");
        a.setNomApprenant("Apprenant-demo-001");
        a.setStatut(tn.esprit.speakup.certificationservice.enums.StatutAttestation.EMISE);
        a.setNiveauAtteint(tn.esprit.speakup.certificationservice.enums.NiveauCECRL.B2);
        a.setLangue(tn.esprit.speakup.certificationservice.enums.Langue.FR);
        a.setDateEmission(java.time.LocalDateTime.of(2026,12,30,12,0));
        a.setNumero("CERT-DEMO-00001");
        a.setCodeVerification("0123456789ABCDEF0123456789ABCDEF");
        a = attestations.saveAndFlush(a);
        String path = "/api/attestations/" + a.getId() + "/pdf";
        assertThat(call(path,null,null).statusCode()).isEqualTo(401);
        call("/api/regles","APPRENANT",null);
        var req = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Authorization","Bearer APPRENANT").build();
        var response = http.send(req,HttpResponse.BodyHandlers.ofByteArray());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type")).contains("application/pdf");
        var bytes = response.body();
        java.nio.file.Files.write(java.nio.file.Path.of("target/demo.pdf"), bytes);
        String checkPath = "/api/attestations/controle/" + a.getCodeVerification();
        try (var doc = org.apache.pdfbox.Loader.loadPDF(bytes)) {
            assertThat(doc.getNumberOfPages()).isOne();
            assertThat(new org.apache.pdfbox.text.PDFTextStripper().getText(doc)).contains(a.getNumero(),"B2","français");
            var renderer = new org.apache.pdfbox.rendering.PDFRenderer(doc);
            var img = renderer.renderImage(0,2);
            javax.imageio.ImageIO.write(renderer.renderImage(0),"png",new java.io.File("target/demo.png"));
            int w = img.getWidth(), h = img.getHeight();
            var src = new com.google.zxing.RGBLuminanceSource(w,h,img.getRGB(0,0,w,h,null,0,w));
            var bitmap = new com.google.zxing.BinaryBitmap(new com.google.zxing.common.HybridBinarizer(src));
            assertThat(new com.google.zxing.qrcode.QRCodeReader().decode(bitmap).getText())
                    .isEqualTo("http://localhost:8089" + checkPath);
        }
        var page = call(checkPath,null,null);
        assertThat(page.statusCode()).isEqualTo(200);
        assertThat(page.body()).contains("Attestation valide").doesNotContain(a.getApprenantId(),a.getNomApprenant());
        assertThat(call("/api/attestations/controle/inconnu",null,null).statusCode()).isEqualTo(404);
        a.setApprenantId("autre");
        attestations.saveAndFlush(a);
        assertThat(call(path,"APPRENANT",null).statusCode()).isEqualTo(403);
        assertThat(call(path,"ADMIN",null).statusCode()).isEqualTo(200);
        a.setStatut(tn.esprit.speakup.certificationservice.enums.StatutAttestation.REVOQUEE);
        attestations.saveAndFlush(a);
        assertThat(call(path,"ADMIN",null).statusCode()).isEqualTo(410);
        assertThat(call(checkPath,null,null).body()).contains("révoquée");
    }
    @Test void permissions() throws Exception {
        assertThat(call("/api/regles", null, null).statusCode()).isEqualTo(401);
        assertThat(call("/api/regles", "APPRENANT", "{}").statusCode()).isEqualTo(403);
        assertThat(call("/api/regles", "ADMIN", "{}").statusCode()).isEqualTo(400);
        assertThat(call("/api/niveaux/autre", "APPRENANT", null).statusCode()).isEqualTo(403);
        assertThat(call("/api/niveaux/apprenant-demo-001/FR", "APPRENANT", null).statusCode()).isEqualTo(200);
        assertThat(call("/api/attestations", "APPRENANT", "{\"apprenantId\":\"autre\",\"langue\":\"FR\"}").statusCode()).isEqualTo(403);
    }

    @Test void metriques() throws Exception {
        var res = call("/actuator/prometheus", "ADMIN", null);
        assertThat(res.statusCode()).isEqualTo(200);
        assertThat(res.body()).contains("ms5_attestations", "ms5_evenements_traites");
    }

    @Test void crudRegles() throws Exception {
        String url = "/api/regles";
        String body = "{\"niveau\":\"B1\",\"noteMinimale\":10,\"nbSessionsMin\":1}";
        var mapper = new tools.jackson.databind.ObjectMapper();
        var list = mapper.readTree(call(url, "ADMIN", null).body());
        long id = java.util.stream.StreamSupport.stream(list.spliterator(), false)
                .filter(n -> "B1".equals(n.path("niveau").asString())).findFirst().orElseThrow().path("id").asLong();
        var req = HttpRequest.newBuilder(URI.create("http://localhost:" + port + url + "/" + id))
                .header("Authorization", "Bearer ADMIN").header("Content-Type", "application/json");
        assertThat(http.send(req.PUT(HttpRequest.BodyPublishers.ofString(body.replace("10", "11"))).build(),
                HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(200);
        assertThat(http.send(req.DELETE().build(), HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(204);
        assertThat(call(url, "ADMIN", body).statusCode()).isEqualTo(201);
        assertThat(call(url, "ADMIN", body).statusCode()).isEqualTo(409);
    }

    @Test void documentation() throws Exception {
        var response = call("/api-docs", null, null);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("bearerAuth", "ErreurMS5", "/api/attestations", "422", "503", "AttestationRequest");
    }
}