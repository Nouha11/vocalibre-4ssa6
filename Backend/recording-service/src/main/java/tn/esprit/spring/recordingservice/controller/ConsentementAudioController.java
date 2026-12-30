
package tn.esprit.spring.recordingservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import tn.esprit.spring.recordingservice.entity.ConsentementAudio;
import tn.esprit.spring.recordingservice.service.ConsentementAudioService;

import java.util.List;

@RestController
@Tag(name = "Consentements", description = "Consentement audio des apprenants")
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Jeton absent ou expire", content = @Content),
        @ApiResponse(responseCode = "403", description = "Role insuffisant", content = @Content)
})
@RequestMapping("/api/consentements")
@RequiredArgsConstructor
public class ConsentementAudioController {

    private final ConsentementAudioService consentementAudioService;

    // 1. Ajouter un consentement
    @Operation(summary = "Ajouter un consentement")
    @ApiResponse(responseCode = "201", description = "Consentement enregistre, l'analyse peut commencer")
    @ApiResponse(responseCode = "400", description = "enregistrement.id manquant ou consentement refuse", content = @Content)
    @ApiResponse(responseCode = "404", description = "Enregistrement introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Consentement deja donne", content = @Content)
    @PostMapping
    public ResponseEntity<ConsentementAudio> ajouter(
            @RequestBody ConsentementAudio consentement) {

        ConsentementAudio nouveauConsentement =
                consentementAudioService.ajouter(consentement);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(nouveauConsentement);
    }

    // 2. Récupérer tous les consentements
    @Operation(summary = "Récupérer tous les consentements")
    @ApiResponse(responseCode = "200", description = "Liste des consentements")
    @GetMapping
    public ResponseEntity<List<ConsentementAudio>> recupererTous() {

        return ResponseEntity.ok(
                consentementAudioService.recupererTous()
        );
    }

    // 3. Récupérer un consentement par son ID
    @Operation(summary = "Récupérer un consentement par son ID")
    @ApiResponse(responseCode = "200", description = "Consentement trouve")
    @ApiResponse(responseCode = "404", description = "Consentement introuvable", content = @Content)
    @GetMapping("/{id}")
    public ResponseEntity<ConsentementAudio> recupererParId(
            @PathVariable Long id) {

        return consentementAudioService.recupererParId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // 4. Récupérer le consentement d'un enregistrement
    @Operation(summary = "Récupérer le consentement d'un enregistrement")
    @ApiResponse(responseCode = "200", description = "Consentement trouve")
    @ApiResponse(responseCode = "404", description = "Aucun consentement pour cet enregistrement", content = @Content)
    @GetMapping("/enregistrement/{enregistrementId}")
    public ResponseEntity<ConsentementAudio> recupererParEnregistrement(
            @PathVariable Long enregistrementId) {

        return consentementAudioService
                .recupererParEnregistrement(enregistrementId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // 5. Vérifier si un enregistrement possède un consentement
    @Operation(summary = "Vérifier si un enregistrement possède un consentement")
    @ApiResponse(responseCode = "200", description = "true ou false")
    @GetMapping("/enregistrement/{enregistrementId}/existe")
    public ResponseEntity<Boolean> possedeConsentement(
            @PathVariable Long enregistrementId) {

        return ResponseEntity.ok(
                consentementAudioService.possedeConsentement(enregistrementId)
        );
    }
}
