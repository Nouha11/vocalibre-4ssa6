package tn.esprit.speakup.exam.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tn.esprit.speakup.exam.dto.NoteExamenDto;
import tn.esprit.speakup.exam.dto.ReponseRequest;
import tn.esprit.speakup.exam.dto.SessionDto;
import tn.esprit.speakup.exam.dto.SessionRequest;
import tn.esprit.speakup.exam.dto.SessionResponse;
import tn.esprit.speakup.exam.service.NoteService;
import tn.esprit.speakup.exam.service.SessionService;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;
    private final NoteService noteService;

    // 1. Démarrer une session d'examen (APPRENANT) -> appelle content-service
    @PostMapping
    public ResponseEntity<SessionResponse> creerSession(@Valid @RequestBody SessionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sessionService.creer(req));
    }

    // 2. Consulter l'état d'une session
    @GetMapping("/{id}")
    public SessionDto getSession(@PathVariable Long id) {
        return sessionService.detail(id);
    }

    // 3. Démarrer la préparation (CREEE -> EN_PREPARATION)
    @PostMapping("/{id}/preparation/start")
    public SessionDto demarrerPreparation(@PathVariable Long id) {
        return sessionService.demarrerPreparation(id);
    }

    // 4. Démarrer le passage oral (EN_PREPARATION -> EN_PASSAGE)
    @PostMapping("/{id}/passage/start")
    public SessionDto demarrerPassage(@PathVariable Long id) {
        return sessionService.demarrerPassage(id);
    }

    // 5. Associer un enregistrement à une étape (202 Accepted : l'analyse IA est asynchrone)
    @PostMapping("/{id}/reponses")
    public ResponseEntity<SessionDto> associerReponse(@PathVariable Long id,
                                                      @Valid @RequestBody ReponseRequest req) {
        sessionService.associerReponse(id, req);
        noteService.appliquerAnalyse(req.enregistrementId()); // si l'analyse est déjà arrivée
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(sessionService.detail(id));
    }

    // 6. Consulter la note de l'épreuve (null tant qu'aucune note n'existe)
    @GetMapping("/{id}/note")
    public NoteExamenDto getNote(@PathVariable Long id) {
        return sessionService.detail(id).noteExamen();
    }

    // 7. Valider la note : le formateur ne saisit plus de note dans exam.
    //    exam lit les corrections VALIDEE de chaque étape dans feedback-service
    //    et calcule noteAjusteeFormateur = moyenne des noteGlobale.
    //    409 si une correction manque ou n'est pas VALIDEE, 503 si feedback est arrêté.
    @PutMapping("/{id}/note")
    public SessionDto validerNote(@PathVariable Long id) {
        return noteService.validerNote(id);
    }

    // 8. Historique des épreuves d'un apprenant (appelé par certification-service)
    @GetMapping
    public List<SessionDto> getHistorique(@RequestParam(required = false) String apprenantId) {
        return sessionService.lister(apprenantId);
    }
}
