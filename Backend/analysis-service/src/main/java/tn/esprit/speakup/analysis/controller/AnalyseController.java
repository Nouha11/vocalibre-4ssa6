package tn.esprit.speakup.analysis.controller;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import tn.esprit.speakup.analysis.dto.ErreurDto;
import tn.esprit.speakup.analysis.model.RapportAnalyse;
import tn.esprit.speakup.analysis.repository.RapportAnalyseRepository;
import tn.esprit.speakup.analysis.service.AnalyseService;

@RestController
@RequestMapping("/api/analyses")
@RequiredArgsConstructor
@Tag(name = "Analyses", description = "Resultats de l'analyse des enregistrements")
public class AnalyseController {

    private final AnalyseService analyseService;
    private final RapportAnalyseRepository repository;

    // Erreurs recurrentes d'un apprenant (appele par content-service pour les recommandations)
    @GetMapping("/apprenants/{apprenantId}/erreurs")
    @Operation(summary = "Erreurs recurrentes d'un apprenant")
    @ApiResponse(responseCode = "200", description = "Erreurs, de la plus frequente a la moins frequente")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide")
    public List<ErreurDto> erreurs(@PathVariable String apprenantId) {
        return analyseService.erreursRecurrentes(apprenantId);
    }

    // Rapport complet d'un enregistrement
    @GetMapping("/{enregistrementId}")
    @Operation(summary = "Rapport complet d'un enregistrement")
    @ApiResponse(responseCode = "200", description = "Rapport trouve")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide")
    @ApiResponse(responseCode = "404", description = "Enregistrement pas encore analyse")
    public ResponseEntity<RapportAnalyse> rapport(@PathVariable Long enregistrementId) {
        return ResponseEntity.of(repository.findByEnregistrementId(enregistrementId));
    }

    // Historique des analyses d'un apprenant
    @GetMapping
    @Operation(summary = "Historique des analyses d'un apprenant")
    @ApiResponse(responseCode = "200", description = "Rapports, du plus recent au plus ancien")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide")
    public List<RapportAnalyse> historique(@RequestParam String apprenantId) {
        return repository.findByApprenantIdOrderByDateAnalyseDesc(apprenantId);
    }
}
