package tn.esprit.speakup.certificationservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.HtmlUtils;
import tn.esprit.speakup.certificationservice.enums.StatutAttestation;
import tn.esprit.speakup.certificationservice.repositories.AttestationRepository;
import tn.esprit.speakup.certificationservice.services.AttestationPdf;
import java.io.IOException;

@RestController
@RequestMapping("/api/attestations")
@RequiredArgsConstructor
public class DocumentController {
    private final AttestationRepository repository;
    private final AttestationPdf pdf;

    @Operation(summary="Télécharger une attestation active (titulaire ou administrateur)")
    @GetMapping(value="/{id}/pdf", produces=MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> download(@PathVariable Long id, Authentication auth) throws IOException {
        var a = repository.findById(id).orElse(null);
        if (a == null) return ResponseEntity.notFound().build();
        if (auth != null && !auth.getName().equals(a.getApprenantId()) &&
                auth.getAuthorities().stream().noneMatch(r -> "ROLE_ADMIN".equals(r.getAuthority())))
            return ResponseEntity.status(403).build();
        if (a.getStatut() != StatutAttestation.EMISE) return ResponseEntity.status(410).build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(a.getNumero() + ".pdf").build().toString())
                .body(pdf.render(a));
    }

    @Operation(summary="Consulter le statut public par QR, sans identité du titulaire")
    @SecurityRequirements
    @GetMapping(value="/controle/{code}", produces="text/html;charset=UTF-8")
    public ResponseEntity<String> check(@PathVariable String code) {
        var a = repository.findByCodeVerification(code).orElse(null);
        boolean ok = a != null && a.getStatut() == StatutAttestation.EMISE;
        String title = a == null ? "Attestation introuvable" : ok ? "Attestation valide" : "Attestation révoquée";
        String detail = a == null ? "Vérifiez le lien ou contactez Vocalibre." :
                HtmlUtils.htmlEscape(a.getNumero()) + " · " + a.getLangue() + " · " + a.getNiveauAtteint()
                + "<p>Émise le " + a.getDateEmission().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) + "</p>";
        return ResponseEntity.status(a == null ? 404 : ok ? 200 : 410)
                .cacheControl(CacheControl.noStore()).header("Referrer-Policy","no-referrer")
                .header("X-Robots-Tag","noindex, nofollow")
                .body("""
                    <!doctype html><html lang="fr"><meta charset="utf-8">
                    <meta name="viewport" content="width=device-width,initial-scale=1">
                    <title>Vocalibre | Vérification</title>
                    <body style="background:#122b45;font:18px system-ui;padding:6vw">
                    <main style="margin:auto;max-width:32rem;padding:2rem;background:#fcfaf4;border-top:6px solid #dead57">
                    <b>VOCALIBRE</b><h1 style="color:%s">%s</h1>%s</main></body></html>
                    """.formatted(ok ? "#006f69" : "#982c26", title, detail));
    }
}