package tn.esprit.spring.recordingservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import tn.esprit.spring.recordingservice.entity.Enregistrement;
import tn.esprit.spring.recordingservice.service.EnregistrementService;
import tn.esprit.spring.recordingservice.service.StockageAudioService;

import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "Enregistrements", description = "Enregistrements audio des apprenants")
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Jeton absent ou expire", content = @Content),
        @ApiResponse(responseCode = "403", description = "Role insuffisant", content = @Content)
})
@RequestMapping("/api/enregistrements")
@RequiredArgsConstructor
public class EnregistrementController {

    private final EnregistrementService enregistrementService;
    private final StockageAudioService stockageAudioService;

    // 0. Deposer le fichier audio. Le chemin rendu est a mettre dans cheminStockage de l'enregistrement
    @Operation(summary = "Deposer le fichier audio (WAV) avant de creer l'enregistrement")
    @ApiResponse(responseCode = "201", description = "Fichier garde, son chemin est rendu")
    @ApiResponse(responseCode = "400", description = "Le fichier n'est pas un WAV", content = @Content)
    @PostMapping(value = "/audio", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> deposerAudio(@RequestParam("fichier") MultipartFile fichier) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("cheminStockage", stockageAudioService.enregistrer(fichier)));
    }

    // 1. Ajouter un enregistrement
    @Operation(summary = "Ajouter un enregistrement")
    @ApiResponse(responseCode = "201", description = "Enregistrement cree")
    @ApiResponse(responseCode = "400", description = "sujetId manquant", content = @Content)
    @ApiResponse(responseCode = "404", description = "Sujet introuvable dans content-service", content = @Content)
    @ApiResponse(responseCode = "503", description = "content-service indisponible", content = @Content)
    @PostMapping
    public ResponseEntity<Enregistrement> ajouter(
            @RequestBody Enregistrement enregistrement) {

        Enregistrement nouvelEnregistrement =
                enregistrementService.ajouter(enregistrement);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(nouvelEnregistrement);
    }

    // 2. Récupérer tous les enregistrements
    @Operation(summary = "Récupérer tous les enregistrements")
    @ApiResponse(responseCode = "200", description = "Liste des enregistrements")
    @GetMapping
    public ResponseEntity<List<Enregistrement>> recupererTous() {

        return ResponseEntity.ok(
                enregistrementService.recupererTous()
        );
    }

    // 3. Récupérer un enregistrement par son ID
    @Operation(summary = "Récupérer un enregistrement par son ID")
    @ApiResponse(responseCode = "200", description = "Enregistrement trouve")
    @ApiResponse(responseCode = "404", description = "Enregistrement introuvable", content = @Content)
    @GetMapping("/{id}")
    public ResponseEntity<Enregistrement> recupererParId(
            @PathVariable Long id) {

        return enregistrementService.recupererParId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // 3 bis. Ecouter la voix : le formateur l'entend avant de noter
    @Operation(summary = "Ecouter un enregistrement (l'apprenant, le formateur de cette langue ou l'admin)")
    @ApiResponse(responseCode = "200", description = "Fichier WAV")
    @ApiResponse(responseCode = "404", description = "Enregistrement ou fichier audio introuvable", content = @Content)
    @GetMapping(value = "/{id}/audio", produces = "audio/wav")
    public ResponseEntity<Resource> ecouter(@PathVariable Long id) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(enregistrementService.lireAudio(id));
    }

    // 4. Récupérer les enregistrements d'un utilisateur
    @Operation(summary = "Récupérer les enregistrements d'un utilisateur")
    @ApiResponse(responseCode = "200", description = "Enregistrements de l'utilisateur")
    @GetMapping("/utilisateur/{utilisateurId}")
    public ResponseEntity<List<Enregistrement>> recupererParUtilisateur(
            @PathVariable Long utilisateurId) {

        return ResponseEntity.ok(
                enregistrementService.recupererParUtilisateur(utilisateurId)
        );
    }

    // 5. Récupérer les enregistrements d'un utilisateur pour un sujet
    @Operation(summary = "Récupérer les enregistrements d'un utilisateur pour un sujet")
    @ApiResponse(responseCode = "200", description = "Enregistrements de l'utilisateur pour ce sujet")
    @GetMapping("/utilisateur/{utilisateurId}/sujet/{sujetId}")
    public ResponseEntity<List<Enregistrement>> recupererParUtilisateurEtSujet(
            @PathVariable Long utilisateurId,
            @PathVariable Long sujetId) {

        return ResponseEntity.ok(
                enregistrementService.recupererParUtilisateurEtSujet(
                        utilisateurId, sujetId
                )
        );
    }

    // 6. Modifier le nom du fichier ou la duree (champs absents : inchanges)
    @Operation(summary = "Modifier le nom du fichier ou la duree (champs absents : inchanges)")
    @ApiResponse(responseCode = "200", description = "Enregistrement modifie")
    @ApiResponse(responseCode = "400", description = "Duree invalide", content = @Content)
    @ApiResponse(responseCode = "404", description = "Enregistrement introuvable", content = @Content)
    @PutMapping("/{id}")
    public ResponseEntity<Enregistrement> modifier(
            @PathVariable Long id, @RequestBody Enregistrement modification) {
        return ResponseEntity.ok(enregistrementService.modifier(id, modification));
    }

    // 7. Supprimer un enregistrement et son consentement
    @Operation(summary = "Supprimer un enregistrement et son consentement")
    @ApiResponse(responseCode = "204", description = "Enregistrement et consentement supprimes")
    @ApiResponse(responseCode = "404", description = "Enregistrement introuvable", content = @Content)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        enregistrementService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
