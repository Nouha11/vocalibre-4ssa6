package tn.esprit.speakup.exam.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tn.esprit.speakup.exam.dto.NoteExamenDto;
import tn.esprit.speakup.exam.dto.ReponseRequest;
import tn.esprit.speakup.exam.dto.SessionDto;
import tn.esprit.speakup.exam.dto.SessionRequest;
import tn.esprit.speakup.exam.dto.SessionResponse;
import tn.esprit.speakup.exam.dto.SessionUpdateRequest;
import tn.esprit.speakup.exam.service.NoteService;
import tn.esprit.speakup.exam.service.SessionService;

@RestController
@Tag(name = "Sessions", description = "Epreuves blanches et notes")
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Jeton absent ou expire", content = @Content),
        @ApiResponse(responseCode = "403", description = "Role insuffisant", content = @Content)
})
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;
    private final NoteService noteService;

    // 1. Démarrer une session d'examen (APPRENANT) -> appelle content-service
    @Operation(summary = "Démarrer une session d'examen (APPRENANT) -> appelle content-service")
    @ApiResponse(responseCode = "201", description = "Session creee avec son sujet")
    @ApiResponse(responseCode = "400", description = "Donnees invalides", content = @Content)
    @ApiResponse(responseCode = "404", description = "Aucun sujet pour ces criteres", content = @Content)
    @ApiResponse(responseCode = "503", description = "content-service indisponible", content = @Content)
    @PostMapping
    public ResponseEntity<SessionResponse> creerSession(@Valid @RequestBody SessionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sessionService.creer(req));
    }

    // 2. Consulter l'état d'une session
    @Operation(summary = "Consulter l'état d'une session")
    @ApiResponse(responseCode = "200", description = "Session trouvee")
    @ApiResponse(responseCode = "404", description = "Session introuvable", content = @Content)
    @GetMapping("/{id}")
    public SessionDto getSession(@PathVariable Long id) {
        return sessionService.detail(id);
    }

    // 3. Démarrer la préparation (CREEE -> EN_PREPARATION)
    @Operation(summary = "Démarrer la préparation (CREEE -> EN_PREPARATION)")
    @ApiResponse(responseCode = "200", description = "Preparation demarree")
    @ApiResponse(responseCode = "404", description = "Session introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "La session a deja commence", content = @Content)
    @PostMapping("/{id}/preparation/start")
    public SessionDto demarrerPreparation(@PathVariable Long id) {
        return sessionService.demarrerPreparation(id);
    }

    // 4. Démarrer le passage oral (EN_PREPARATION -> EN_PASSAGE)
    @Operation(summary = "Démarrer le passage oral (EN_PREPARATION -> EN_PASSAGE)")
    @ApiResponse(responseCode = "200", description = "Passage demarre")
    @ApiResponse(responseCode = "404", description = "Session introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "La preparation n'est pas en cours", content = @Content)
    @PostMapping("/{id}/passage/start")
    public SessionDto demarrerPassage(@PathVariable Long id) {
        return sessionService.demarrerPassage(id);
    }

    // 5. Associer un enregistrement à une étape (202 Accepted : l'analyse IA est asynchrone)
    @Operation(summary = "Associer un enregistrement à une étape (202 Accepted : l'analyse IA est asynchrone)")
    @ApiResponse(responseCode = "202", description = "Reponse recue, analyse en cours")
    @ApiResponse(responseCode = "400", description = "Donnees invalides", content = @Content)
    @ApiResponse(responseCode = "404", description = "Session ou question introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Passage non commence ou question deja repondue", content = @Content)
    @PostMapping("/{id}/reponses")
    public ResponseEntity<SessionDto> associerReponse(@PathVariable Long id,
                                                      @Valid @RequestBody ReponseRequest req) {
        sessionService.associerReponse(id, req);
        noteService.appliquerAnalyse(req.enregistrementId()); // si l'analyse est déjà arrivée
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(sessionService.detail(id));
    }

    // 6. Consulter la note de l'épreuve (null tant qu'aucune note n'existe)
    @Operation(summary = "Consulter la note de l'épreuve (null tant qu'aucune note n'existe)")
    @ApiResponse(responseCode = "200", description = "Note de la session")
    @ApiResponse(responseCode = "404", description = "Session introuvable", content = @Content)
    @GetMapping("/{id}/note")
    public NoteExamenDto getNote(@PathVariable Long id) {
        return sessionService.detail(id).noteExamen();
    }

    // 7. Valider la note : le formateur ne saisit plus de note dans exam.
    //    exam lit les corrections VALIDEE de chaque étape dans feedback-service
    //    et calcule noteAjusteeFormateur = moyenne des noteGlobale.
    //    409 si une correction manque ou n'est pas VALIDEE, 503 si feedback est arrêté.
    @Operation(summary = "Valider la note")
    @ApiResponse(responseCode = "200", description = "Note validee")
    @ApiResponse(responseCode = "404", description = "Session introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Une correction manque ou n'est pas validee", content = @Content)
    @ApiResponse(responseCode = "503", description = "feedback-service indisponible", content = @Content)
    // Role verifie ici (et pas dans NoteService) : le consumer RabbitMQ appelle aussi
    // noteService.validerNote(), sans utilisateur connecte.
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN')")
    @PutMapping("/{id}/note")
    public SessionDto validerNote(@PathVariable Long id) {
        return noteService.validerNote(id);
    }

    // 8. Historique des épreuves d'un apprenant (appelé par certification-service)
    @Operation(summary = "Historique des épreuves d'un apprenant (appelé par certification-service)")
    @ApiResponse(responseCode = "200", description = "Liste des sessions")
    @GetMapping
    public List<SessionDto> getHistorique(@RequestParam(required = false) String apprenantId) {
        return sessionService.lister(apprenantId);
    }

    // 9. Supprimer une session (ses etapes et sa note sont supprimees avec elle)
    @Operation(summary = "Supprimer une session (ses etapes et sa note sont supprimees avec elle)")
    @ApiResponse(responseCode = "204", description = "Session supprimee")
    @ApiResponse(responseCode = "404", description = "Session introuvable", content = @Content)
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        sessionService.supprimer(id);
        return ResponseEntity.noContent().build();
    }

    // 10. Modifier une session tant qu'elle n'a pas commencé (un nouveau sujet est tiré)
    @Operation(summary = "Modifier une session pas encore commencée (un nouveau sujet est tiré)")
    @ApiResponse(responseCode = "200", description = "Session modifiee, avec son nouveau sujet")
    @ApiResponse(responseCode = "400", description = "Donnees invalides", content = @Content)
    @ApiResponse(responseCode = "404", description = "Session introuvable, ou aucun sujet pour ces criteres", content = @Content)
    @ApiResponse(responseCode = "409", description = "La session a deja commence", content = @Content)
    @ApiResponse(responseCode = "503", description = "content-service indisponible", content = @Content)
    @PutMapping("/{id}")
    public SessionResponse modifier(@PathVariable Long id, @Valid @RequestBody SessionUpdateRequest req) {
        return sessionService.modifier(id, req);
    }
}
