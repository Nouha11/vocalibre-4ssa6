package tn.esprit.speakup.analysis.controller;

import java.util.List;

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
public class AnalyseController {

    private final AnalyseService analyseService;
    private final RapportAnalyseRepository repository;

    // Erreurs recurrentes d'un apprenant (appele par content-service pour les recommandations)
    @GetMapping("/apprenants/{apprenantId}/erreurs")
    public List<ErreurDto> erreurs(@PathVariable String apprenantId) {
        return analyseService.erreursRecurrentes(apprenantId);
    }

    // Rapport complet d'un enregistrement
    @GetMapping("/{enregistrementId}")
    public ResponseEntity<RapportAnalyse> rapport(@PathVariable Long enregistrementId) {
        return ResponseEntity.of(repository.findByEnregistrementId(enregistrementId));
    }

    // Historique des analyses d'un apprenant
    @GetMapping
    public List<RapportAnalyse> historique(@RequestParam String apprenantId) {
        return repository.findByApprenantIdOrderByDateAnalyseDesc(apprenantId);
    }
}
