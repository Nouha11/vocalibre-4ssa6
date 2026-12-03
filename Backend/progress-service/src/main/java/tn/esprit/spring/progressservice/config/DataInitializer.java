package tn.esprit.spring.progressservice.config;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import tn.esprit.spring.progressservice.entity.AlerteFormateur;
import tn.esprit.spring.progressservice.entity.IndicateurCritere;
import tn.esprit.spring.progressservice.entity.ProgressionApprenant;
import tn.esprit.spring.progressservice.enums.*;
import tn.esprit.spring.progressservice.repository.AlerteFormateurRepository;
import tn.esprit.spring.progressservice.repository.IndicateurCritereRepository;
import tn.esprit.spring.progressservice.repository.ProgressionApprenantRepository;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final ProgressionApprenantRepository progressionRepo;
    private final IndicateurCritereRepository indicateurRepo;
    private final AlerteFormateurRepository alerteRepo;

    @Override
    public void run(ApplicationArguments args) {
        if (progressionRepo.count() > 0) {
            log.info("DataInitializer: data already present, skipping.");
            return;
        }

        log.info("DataInitializer: inserting sample data...");

        // ── Progressions ──────────────────────────────────────────────
        ProgressionApprenant p1 = progressionRepo.save(new ProgressionApprenant(
                null, "apprenant-001", Langue.FR, Niveau.B2, Niveau.B1,
                LocalDateTime.of(2026, 10, 1, 9, 0), List.of()));

        ProgressionApprenant p2 = progressionRepo.save(new ProgressionApprenant(
                null, "apprenant-002", Langue.EN, Niveau.C1, Niveau.B2,
                LocalDateTime.of(2026, 10, 5, 10, 0), List.of()));

        ProgressionApprenant p3 = progressionRepo.save(new ProgressionApprenant(
                null, "apprenant-003", Langue.FR, Niveau.C1, Niveau.B2,
                LocalDateTime.of(2026, 10, 10, 11, 0), List.of()));

        ProgressionApprenant p4 = progressionRepo.save(new ProgressionApprenant(
                null, "apprenant-004", Langue.EN, Niveau.B2, Niveau.B1,
                LocalDateTime.of(2026, 10, 15, 8, 30), List.of()));

        // ── Indicateurs ───────────────────────────────────────────────
        indicateurRepo.saveAll(List.of(
                new IndicateurCritere(null, Critere.PRONONCIATION, 72.5, LocalDateTime.of(2026, 10, 2, 9, 0),  "src-001", p1),
                new IndicateurCritere(null, Critere.FLUIDITE,      65.0, LocalDateTime.of(2026, 10, 2, 9, 5),  "src-002", p1),
                new IndicateurCritere(null, Critere.INTONATION,    80.0, LocalDateTime.of(2026, 10, 2, 9, 10), "src-003", p1),
                new IndicateurCritere(null, Critere.PRONONCIATION, 78.0, LocalDateTime.of(2026, 10, 15, 9, 0), "src-004", p1),
                new IndicateurCritere(null, Critere.FLUIDITE,      70.0, LocalDateTime.of(2026, 10, 15, 9, 5), "src-005", p1),
                new IndicateurCritere(null, Critere.LEXIQUE,       55.0, LocalDateTime.of(2026, 10, 6, 10, 0), "src-006", p2),
                new IndicateurCritere(null, Critere.GRAMMAIRE,     60.0, LocalDateTime.of(2026, 10, 6, 10, 5), "src-007", p2),
                new IndicateurCritere(null, Critere.COHERENCE,     58.5, LocalDateTime.of(2026, 10, 6, 10, 10),"src-008", p2),
                new IndicateurCritere(null, Critere.PRONONCIATION, 90.0, LocalDateTime.of(2026, 10, 11, 11, 0),"src-009", p3),
                new IndicateurCritere(null, Critere.FLUIDITE,      85.0, LocalDateTime.of(2026, 10, 11, 11, 5),"src-010", p3),
                new IndicateurCritere(null, Critere.GRAMMAIRE,     40.0, LocalDateTime.of(2026, 10, 16, 8, 30),"src-011", p4),
                new IndicateurCritere(null, Critere.LEXIQUE,       42.0, LocalDateTime.of(2026, 10, 16, 8, 35),"src-012", p4)
        ));

        // ── Alertes ───────────────────────────────────────────────────
        alerteRepo.saveAll(List.of(
                new AlerteFormateur(null, "apprenant-002", 10L, TypeAlerte.STAGNATION,
                        "L'apprenant stagne sur le critère LEXIQUE depuis 3 séances.",
                        LocalDateTime.of(2026, 10, 20, 8, 0), false, p2),
                new AlerteFormateur(null, "apprenant-004", 10L, TypeAlerte.BAISSE,
                        "Baisse significative du score GRAMMAIRE détectée.",
                        LocalDateTime.of(2026, 10, 21, 9, 0), false, p4),
                new AlerteFormateur(null, "apprenant-001", 10L, TypeAlerte.INACTIVITE,
                        "Aucune session enregistrée depuis 10 jours.",
                        LocalDateTime.of(2026, 10, 22, 10, 0), true, p1),
                new AlerteFormateur(null, "apprenant-003", 11L, TypeAlerte.STAGNATION,
                        "Progression FLUIDITE stable sans amélioration notable.",
                        LocalDateTime.of(2026, 10, 23, 11, 0), false, p3)
        ));

        log.info("DataInitializer: sample data inserted successfully.");
    }
}
