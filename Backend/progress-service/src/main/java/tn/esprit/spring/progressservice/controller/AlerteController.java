package tn.esprit.spring.progressservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.spring.progressservice.entity.AlerteFormateur;
import tn.esprit.spring.progressservice.service.IProgressionService;

import java.util.List;

@RestController
@RequestMapping("/api/alertes")
@RequiredArgsConstructor
@Tag(name = "Alertes", description = "CRUD alertes de difficulté destinées au formateur")
public class AlerteController {

    private final IProgressionService progressionService;

    // ---- CREATE ----

    @PostMapping
    @Operation(summary = "Créer une alerte")
    public ResponseEntity<AlerteFormateur> createAlerte(@RequestBody AlerteFormateur alerte) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(progressionService.createAlerte(alerte));
    }

    // ---- READ ALL ----

    @GetMapping
    @Operation(summary = "Lister les alertes", description = "Filtres optionnels : groupeId et traitee.")
    public ResponseEntity<List<AlerteFormateur>> getAlertes(
            @RequestParam(required = false) Long groupeId,
            @RequestParam(required = false) Boolean traitee) {
        return ResponseEntity.ok(progressionService.getAlertes(groupeId, traitee));
    }

    // ---- READ BY ID ----

    @GetMapping("/{id}")
    @Operation(summary = "Obtenir une alerte par ID")
    public ResponseEntity<AlerteFormateur> getAlerteById(@PathVariable Long id) {
        return ResponseEntity.ok(progressionService.getAlerteById(id));
    }

    // ---- UPDATE ----

    @PutMapping("/{id}")
    @Operation(summary = "Mettre à jour une alerte")
    public ResponseEntity<AlerteFormateur> updateAlerte(
            @PathVariable Long id,
            @RequestBody AlerteFormateur alerte) {
        return ResponseEntity.ok(progressionService.updateAlerte(id, alerte));
    }

    // ---- MARK AS TREATED ----

    @PutMapping("/{id}/traitee")
    @Operation(summary = "Marquer une alerte comme traitée")
    public ResponseEntity<AlerteFormateur> marquerTraitee(@PathVariable Long id) {
        return ResponseEntity.ok(progressionService.marquerAlertTraitee(id));
    }

    // ---- DELETE ----

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une alerte")
    public ResponseEntity<Void> deleteAlerte(@PathVariable Long id) {
        progressionService.deleteAlerte(id);
        return ResponseEntity.noContent().build();
    }
}
