package tn.esprit.spring.progressservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.spring.progressservice.entity.IndicateurCritere;
import tn.esprit.spring.progressservice.enums.Critere;
import tn.esprit.spring.progressservice.service.IProgressionService;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Tag(name = "Statistiques & Indicateurs", description = "CRUD indicateurs et statistiques établissement")
public class StatistiquesController {

    private final IProgressionService progressionService;

    // ---- CREATE INDICATEUR ----

    @PostMapping("/api/indicateurs")
    @Operation(summary = "Créer un indicateur")
    public ResponseEntity<IndicateurCritere> createIndicateur(
            @RequestBody IndicateurCritere indicateur) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(progressionService.createIndicateur(indicateur));
    }

    // ---- READ ALL INDICATEURS ----

    @GetMapping("/api/indicateurs")
    @Operation(summary = "Lister tous les indicateurs", description = "Filtres optionnels : apprenantId et critere.")
    public ResponseEntity<List<IndicateurCritere>> getIndicateurs(
            @RequestParam(required = false) String apprenantId,
            @RequestParam(required = false) Critere critere) {
        if (apprenantId != null) {
            return ResponseEntity.ok(progressionService.getIndicateurs(apprenantId, critere));
        }
        return ResponseEntity.ok(progressionService.getAllIndicateurs());
    }

    // ---- READ INDICATEUR BY ID ----

    @GetMapping("/api/indicateurs/{id}")
    @Operation(summary = "Obtenir un indicateur par ID")
    public ResponseEntity<IndicateurCritere> getIndicateurById(@PathVariable Long id) {
        return ResponseEntity.ok(progressionService.getIndicateurById(id));
    }

    // ---- UPDATE INDICATEUR ----

    @PutMapping("/api/indicateurs/{id}")
    @Operation(summary = "Mettre à jour un indicateur")
    public ResponseEntity<IndicateurCritere> updateIndicateur(
            @PathVariable Long id,
            @RequestBody IndicateurCritere indicateur) {
        return ResponseEntity.ok(progressionService.updateIndicateur(id, indicateur));
    }

    // ---- DELETE INDICATEUR ----

    @DeleteMapping("/api/indicateurs/{id}")
    @Operation(summary = "Supprimer un indicateur")
    public ResponseEntity<Void> deleteIndicateur(@PathVariable Long id) {
        progressionService.deleteIndicateur(id);
        return ResponseEntity.noContent().build();
    }

    // ---- STATISTIQUES ETABLISSEMENT ----

    @GetMapping("/api/statistiques/etablissement")
    @Operation(summary = "Statistiques établissement")
    public ResponseEntity<Map<String, Object>> getStatistiquesEtablissement() {
        return ResponseEntity.ok(progressionService.getStatistiquesEtablissement());
    }
}
