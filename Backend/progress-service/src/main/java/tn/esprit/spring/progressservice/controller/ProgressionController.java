package tn.esprit.spring.progressservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.spring.progressservice.entity.IndicateurCritere;
import tn.esprit.spring.progressservice.entity.ProgressionApprenant;
import tn.esprit.spring.progressservice.enums.Critere;
import tn.esprit.spring.progressservice.enums.Langue;
import tn.esprit.spring.progressservice.service.IProgressionService;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/progression")
@RequiredArgsConstructor
@Tag(name = "Progression", description = "CRUD progression de l'apprenant")
public class ProgressionController {

    private final IProgressionService progressionService;

    // ---- CREATE ----

    @PostMapping
    @Operation(summary = "Créer une progression")
    public ResponseEntity<ProgressionApprenant> createProgression(
            @RequestBody ProgressionApprenant progression) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(progressionService.createProgression(progression));
    }

    // ---- READ ALL ----

    @GetMapping
    @Operation(summary = "Lister toutes les progressions")
    public ResponseEntity<List<ProgressionApprenant>> getAllProgressions() {
        return ResponseEntity.ok(progressionService.getAllProgressions());
    }

    // ---- READ BY ID ----

    @GetMapping("/{id}")
    @Operation(summary = "Obtenir une progression par ID")
    public ResponseEntity<ProgressionApprenant> getProgressionById(@PathVariable Long id) {
        return ResponseEntity.ok(progressionService.getProgressionById(id));
    }

    // ---- READ BY APPRENANT ----

    @GetMapping("/apprenants/{apprenantId}")
    @Operation(summary = "Synthèse de progression d'un apprenant")
    public ResponseEntity<ProgressionApprenant> getProgression(
            @PathVariable String apprenantId,
            @RequestParam(required = false) Langue langue) {
        return ResponseEntity.ok(progressionService.getProgression(apprenantId, langue));
    }

    // ---- READ COURBES ----

    @GetMapping("/apprenants/{apprenantId}/courbes")
    @Operation(summary = "Courbes par critère")
    public ResponseEntity<List<IndicateurCritere>> getCourbes(
            @PathVariable String apprenantId,
            @RequestParam Critere critere,
            @RequestParam(required = false) LocalDateTime depuis) {
        return ResponseEntity.ok(progressionService.getCourbes(apprenantId, critere, depuis));
    }

    // ---- READ GROUPE ----

    @GetMapping("/groupes/{groupeId}/synthese")
    @Operation(summary = "Synthèse de groupe")
    public ResponseEntity<List<ProgressionApprenant>> getSyntheseGroupe(
            @PathVariable Long groupeId) {
        return ResponseEntity.ok(progressionService.getSyntheseGroupe(groupeId));
    }

    // ---- UPDATE ----

    @PutMapping("/{id}")
    @Operation(summary = "Mettre à jour une progression")
    public ResponseEntity<ProgressionApprenant> updateProgression(
            @PathVariable Long id,
            @RequestBody ProgressionApprenant progression) {
        return ResponseEntity.ok(progressionService.updateProgression(id, progression));
    }

    // ---- DELETE BY ID ----

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une progression par ID")
    public ResponseEntity<Void> deleteProgressionById(@PathVariable Long id) {
        progressionService.deleteProgressionById(id);
        return ResponseEntity.noContent().build();
    }

    // ---- DELETE BY APPRENANT ----

    @DeleteMapping("/apprenants/{apprenantId}")
    @Operation(summary = "Supprimer toutes les progressions d'un apprenant")
    public ResponseEntity<Void> deleteProgression(@PathVariable String apprenantId) {
        progressionService.deleteProgression(apprenantId);
        return ResponseEntity.noContent().build();
    }
}
