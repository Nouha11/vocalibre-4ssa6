package tn.esprit.spring.progressservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.spring.progressservice.entity.AlerteFormateur;
import tn.esprit.spring.progressservice.entity.IndicateurCritere;
import tn.esprit.spring.progressservice.entity.ProgressionApprenant;
import tn.esprit.spring.progressservice.enums.Critere;
import tn.esprit.spring.progressservice.enums.Langue;
import tn.esprit.spring.progressservice.repository.AlerteFormateurRepository;
import tn.esprit.spring.progressservice.repository.IndicateurCritereRepository;
import tn.esprit.spring.progressservice.repository.ProgressionApprenantRepository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProgressionServiceImpl implements IProgressionService {

    private final ProgressionApprenantRepository progressionRepo;
    private final IndicateurCritereRepository indicateurRepo;
    private final AlerteFormateurRepository alerteRepo;

    // ------------------------------------------------------------------ //
    //  Progression CRUD                                                    //
    // ------------------------------------------------------------------ //

    @Override
    @Transactional
    public ProgressionApprenant createProgression(ProgressionApprenant progression) {
        progression.setDerniereMiseAJour(LocalDateTime.now());
        return progressionRepo.save(progression);
    }

    @Override
    public List<ProgressionApprenant> getAllProgressions() {
        return progressionRepo.findAll();
    }

    @Override
    public ProgressionApprenant getProgressionById(Long id) {
        return progressionRepo.findById(id)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                        "Progression introuvable : " + id));
    }

    @Override
    public ProgressionApprenant getProgression(String apprenantId, Langue langue) {
        if (langue != null) {
            return progressionRepo.findByApprenantIdAndLangue(apprenantId, langue)
                    .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                            "Aucune progression trouvée pour l'apprenant " + apprenantId));
        }
        return progressionRepo.findByApprenantId(apprenantId)
                .stream()
                .findFirst()
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                        "Aucune progression trouvée pour l'apprenant " + apprenantId));
    }

    @Override
    @Transactional
    public ProgressionApprenant updateProgression(Long id, ProgressionApprenant updated) {
        ProgressionApprenant existing = getProgressionById(id);
        existing.setApprenantId(updated.getApprenantId());
        existing.setLangue(updated.getLangue());
        existing.setNiveauCible(updated.getNiveauCible());
        existing.setNiveauEstime(updated.getNiveauEstime());
        existing.setDerniereMiseAJour(LocalDateTime.now());
        return progressionRepo.save(existing);
    }

    @Override
    @Transactional
    public void deleteProgressionById(Long id) {
        progressionRepo.deleteById(id);
    }

    @Override
    @Transactional
    public void deleteProgression(String apprenantId) {
        progressionRepo.deleteByApprenantId(apprenantId);
    }

    @Override
    public List<ProgressionApprenant> getSyntheseGroupe(Long groupeId) {
        List<AlerteFormateur> alertes = alerteRepo.findByGroupeId(groupeId);
        List<String> apprenantIds = alertes.stream()
                .map(AlerteFormateur::getApprenantId)
                .distinct()
                .toList();
        return apprenantIds.stream()
                .flatMap(id -> progressionRepo.findByApprenantId(id).stream())
                .toList();
    }

    @Override
    public List<IndicateurCritere> getCourbes(String apprenantId, Critere critere, LocalDateTime depuis) {
        LocalDateTime from = (depuis != null) ? depuis : LocalDateTime.of(2000, 1, 1, 0, 0);
        return indicateurRepo.findByProgression_ApprenantIdAndCritereAndDateMesureAfter(
                apprenantId, critere, from);
    }

    // ------------------------------------------------------------------ //
    //  Indicateurs CRUD                                                    //
    // ------------------------------------------------------------------ //

    @Override
    @Transactional
    public IndicateurCritere createIndicateur(IndicateurCritere indicateur) {
        if (indicateur.getDateMesure() == null) {
            indicateur.setDateMesure(LocalDateTime.now());
        }
        return indicateurRepo.save(indicateur);
    }

    @Override
    public List<IndicateurCritere> getAllIndicateurs() {
        return indicateurRepo.findAll();
    }

    @Override
    public IndicateurCritere getIndicateurById(Long id) {
        return indicateurRepo.findById(id)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                        "Indicateur introuvable : " + id));
    }

    @Override
    @Transactional
    public IndicateurCritere updateIndicateur(Long id, IndicateurCritere updated) {
        IndicateurCritere existing = getIndicateurById(id);
        existing.setCritere(updated.getCritere());
        existing.setValeur(updated.getValeur());
        existing.setDateMesure(updated.getDateMesure() != null ? updated.getDateMesure() : existing.getDateMesure());
        existing.setSourceId(updated.getSourceId());
        return indicateurRepo.save(existing);
    }

    @Override
    @Transactional
    public void deleteIndicateur(Long id) {
        indicateurRepo.deleteById(id);
    }

    @Override
    public List<IndicateurCritere> getIndicateurs(String apprenantId, Critere critere) {
        if (critere != null) {
            return indicateurRepo.findByProgression_ApprenantIdAndCritere(apprenantId, critere);
        }
        return indicateurRepo.findByProgression_ApprenantId(apprenantId);
    }

    // ------------------------------------------------------------------ //
    //  Alertes CRUD                                                        //
    // ------------------------------------------------------------------ //

    @Override
    @Transactional
    public AlerteFormateur createAlerte(AlerteFormateur alerte) {
        if (alerte.getDateCreation() == null) {
            alerte.setDateCreation(LocalDateTime.now());
        }
        return alerteRepo.save(alerte);
    }

    @Override
    public List<AlerteFormateur> getAlertes(Long groupeId, Boolean traitee) {
        if (groupeId != null && traitee != null) {
            return alerteRepo.findByGroupeIdAndTraitee(groupeId, traitee);
        }
        if (groupeId != null) {
            return alerteRepo.findByGroupeId(groupeId);
        }
        if (traitee != null) {
            return alerteRepo.findByTraitee(traitee);
        }
        return alerteRepo.findAll();
    }

    @Override
    public AlerteFormateur getAlerteById(Long id) {
        return alerteRepo.findById(id)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                        "Alerte introuvable : " + id));
    }

    @Override
    @Transactional
    public AlerteFormateur updateAlerte(Long id, AlerteFormateur updated) {
        AlerteFormateur existing = getAlerteById(id);
        existing.setApprenantId(updated.getApprenantId());
        existing.setGroupeId(updated.getGroupeId());
        existing.setType(updated.getType());
        existing.setMessage(updated.getMessage());
        existing.setTraitee(updated.isTraitee());
        return alerteRepo.save(existing);
    }

    @Override
    @Transactional
    public void deleteAlerte(Long id) {
        alerteRepo.deleteById(id);
    }

    @Override
    @Transactional
    public AlerteFormateur marquerAlertTraitee(Long alerteId) {
        AlerteFormateur alerte = getAlerteById(alerteId);
        alerte.setTraitee(true);
        return alerteRepo.save(alerte);
    }

    // ------------------------------------------------------------------ //
    //  Statistiques                                                        //
    // ------------------------------------------------------------------ //

    @Override
    public Map<String, Object> getStatistiquesEtablissement() {
        long totalProgressions = progressionRepo.count();
        long totalAlertes = alerteRepo.count();
        long alertesNonTraitees = alerteRepo.findByTraitee(false).size();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalProgressions", totalProgressions);
        stats.put("totalAlertes", totalAlertes);
        stats.put("alertesNonTraitees", alertesNonTraitees);
        return stats;
    }
}
