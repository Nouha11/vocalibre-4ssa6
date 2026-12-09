package tn.esprit.spring.progressservice.service;

import tn.esprit.spring.progressservice.entity.AlerteFormateur;
import tn.esprit.spring.progressservice.entity.IndicateurCritere;
import tn.esprit.spring.progressservice.entity.ProgressionApprenant;
import tn.esprit.spring.progressservice.enums.Critere;
import tn.esprit.spring.progressservice.enums.Langue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface IProgressionService {

    // --- Progression CRUD ---

    ProgressionApprenant createProgression(ProgressionApprenant progression);

    List<ProgressionApprenant> getAllProgressions();

    ProgressionApprenant getProgressionById(Long id);

    ProgressionApprenant getProgression(String apprenantId, Langue langue);

    ProgressionApprenant updateProgression(Long id, ProgressionApprenant progression);

    void deleteProgressionById(Long id);

    void deleteProgression(String apprenantId);

    List<ProgressionApprenant> getSyntheseGroupe(Long groupeId);

    List<IndicateurCritere> getCourbes(String apprenantId, Critere critere, LocalDateTime depuis);

    // --- Indicateurs CRUD ---

    IndicateurCritere createIndicateur(IndicateurCritere indicateur);

    List<IndicateurCritere> getAllIndicateurs();

    IndicateurCritere getIndicateurById(Long id);

    IndicateurCritere updateIndicateur(Long id, IndicateurCritere indicateur);

    void deleteIndicateur(Long id);

    List<IndicateurCritere> getIndicateurs(String apprenantId, Critere critere);

    // --- Alertes CRUD ---

    AlerteFormateur createAlerte(AlerteFormateur alerte);

    List<AlerteFormateur> getAlertes(Long groupeId, Boolean traitee);

    AlerteFormateur getAlerteById(Long id);

    AlerteFormateur updateAlerte(Long id, AlerteFormateur alerte);

    void deleteAlerte(Long id);

    AlerteFormateur marquerAlertTraitee(Long alerteId);

    // --- Statistiques ---

    Map<String, Object> getStatistiquesEtablissement();
}
