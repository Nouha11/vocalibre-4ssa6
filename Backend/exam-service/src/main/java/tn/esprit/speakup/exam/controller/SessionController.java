package tn.esprit.speakup.exam.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tn.esprit.speakup.exam.dto.SessionRequest;
import tn.esprit.speakup.exam.dto.SessionResponse;
import tn.esprit.speakup.exam.service.SessionService;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    // 1. Démarrer une session d'examen (APPRENANT) -> appelle content-service
    @PostMapping
    public ResponseEntity<SessionResponse> creerSession(@Valid @RequestBody SessionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sessionService.creer(req));
    }

    // 2. Consulter l'état d'une session
    @GetMapping("/{id}")
    public ResponseEntity<String> getSession(@PathVariable Long id) {
        return ResponseEntity.ok("Details de la session " + id);
    }

    // 3. Démarrer la préparation (CREEE -> EN_PREPARATION)
    @PostMapping("/{id}/preparation/start")
    public ResponseEntity<String> demarrerPreparation(@PathVariable Long id) {
        return ResponseEntity.ok("Preparation demarree");
    }

    // 4. Démarrer le passage oral (EN_PREPARATION -> EN_PASSAGE)
    @PostMapping("/{id}/passage/start")
    public ResponseEntity<String> demarrerPassage(@PathVariable Long id) {
        return ResponseEntity.ok("Passage demarre");
    }

    // 5. Associer un enregistrement (202 Accepted : analyse asynchrone)
    @PostMapping("/{id}/reponses")
    public ResponseEntity<String> associerReponse(@PathVariable Long id, @RequestBody Object reponse) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body("Reponse recue, analyse en cours...");
    }

    // 6. Consulter la note de l'épreuve
    @GetMapping("/{id}/note")
    public ResponseEntity<String> getNote(@PathVariable Long id) {
        return ResponseEntity.ok("Note estimee");
    }

    // 7. Ajuster et valider la note (FORMATEUR)
    @PutMapping("/{id}/note")
    public ResponseEntity<String> ajusterNote(@PathVariable Long id, @RequestBody Object noteRequest) {
        return ResponseEntity.ok("Note validee par le formateur");
    }

    // 8. Historique des épreuves par apprenant
    @GetMapping
    public ResponseEntity<String> getHistorique(@RequestParam(required = false) String apprenantId) {
        return ResponseEntity.ok("Historique des sessions");
    }
}