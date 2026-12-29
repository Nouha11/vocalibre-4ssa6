package tn.esprit.spring.objectifservice.config;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tn.esprit.spring.objectifservice.entity.ObjectifCertification;
import tn.esprit.spring.objectifservice.entity.enums.Certification;
import tn.esprit.spring.objectifservice.entity.enums.Langue;
import tn.esprit.spring.objectifservice.entity.enums.NiveauCECRL;
import tn.esprit.spring.objectifservice.entity.enums.StatutObjectif;
import tn.esprit.spring.objectifservice.repository.ObjectifRepository;

import java.time.LocalDate;
import java.util.List;

/**
 * Donnees de test : inserees seulement si la table est vide (pas de doublons au redemarrage).
 * parcoursId 1 (FR B2) et 2 (EN B1) existent dans le data.sql de content-service ;
 * note et nombre de sessions = regles de certification-service (B1 : 10/1, B2 : 12/2).
 */
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final ObjectifRepository repository;

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        repository.saveAll(List.of(
                objectif("ahmed.bensalah", Certification.DELF, Langue.FR, NiveauCECRL.B2,
                        LocalDate.of(2027, 5, 20), StatutObjectif.EN_COURS),
                objectif("mohamed.gharbi", Certification.TCF, Langue.FR, NiveauCECRL.B2,
                        LocalDate.of(2027, 3, 15), StatutObjectif.EN_COURS),
                objectif("yasmine.trabelsi", Certification.IELTS, Langue.EN, NiveauCECRL.B1,
                        LocalDate.of(2027, 4, 10), StatutObjectif.EN_COURS),
                objectif("salma.jebali", Certification.TOEFL, Langue.EN, NiveauCECRL.B1,
                        LocalDate.of(2027, 2, 25), StatutObjectif.ATTEINT),
                objectif("youssef.mansouri", Certification.CAMBRIDGE, Langue.EN, NiveauCECRL.B1,
                        LocalDate.of(2027, 6, 5), StatutObjectif.ABANDONNE)
        ));
        log.info("5 objectifs de test inseres");
    }

    private ObjectifCertification objectif(String apprenantId, Certification certification, Langue langue,
                                           NiveauCECRL niveau, LocalDate dateExamen, StatutObjectif statut) {
        boolean b2 = niveau == NiveauCECRL.B2;
        return ObjectifCertification.builder()
                .apprenantId(apprenantId)
                .certification(certification)
                .langue(langue)
                .niveauCible(niveau)
                .dateExamen(dateExamen)
                .parcoursId(b2 ? 1L : 2L)
                .noteMinimaleRequise(b2 ? 12.0 : 10.0)
                .nbSessionsMinRequis(b2 ? 2 : 1)
                .statut(statut)
                .build();
    }
}
