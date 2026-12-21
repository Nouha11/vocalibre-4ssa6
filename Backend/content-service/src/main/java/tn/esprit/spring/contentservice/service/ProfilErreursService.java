package tn.esprit.spring.contentservice.service;

import java.time.LocalDateTime;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import tn.esprit.spring.contentservice.entity.EvenementTraite;
import tn.esprit.spring.contentservice.entity.ProfilErreurs;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.entity.enums.TypeErreur;
import tn.esprit.spring.contentservice.repository.EvenementTraiteRepository;
import tn.esprit.spring.contentservice.repository.ProfilErreursRepository;

/** Met a jour la copie locale des erreurs d'un apprenant a partir de analysis.completed. */
@Service
@RequiredArgsConstructor
public class ProfilErreursService {

    private static final Logger log = LoggerFactory.getLogger(ProfilErreursService.class);

    private final ProfilErreursRepository profilRepository;
    private final EvenementTraiteRepository evenementRepository;

    /**
     * @param erreursParType ex. {"GRAMMAIRE": 3, "LEXIQUE": 1} : nombre d'erreurs de chaque type dans l'analyse
     * @return false si l'evenement avait deja ete traite (message recu deux fois)
     */
    @Transactional
    public boolean enregistrer(String eventId, String apprenantId, Langue langue,
                               Map<TypeErreur, Integer> erreursParType) {
        // Idempotence : un eventId deja vu est ignore
        if (evenementRepository.existsById(eventId)) {
            log.info("analysis.completed deja traite (eventId={}) : ignore", eventId);
            return false;
        }

        erreursParType.forEach((type, nombre) -> {
            ProfilErreurs profil = profilRepository
                    .findByApprenantIdAndLangueAndTypeErreur(apprenantId, langue, type)
                    .orElseGet(() -> nouveauProfil(apprenantId, langue, type));
            profil.setOccurrences(profil.getOccurrences() + nombre);
            profil.setDerniereMiseAJour(LocalDateTime.now());
            profilRepository.save(profil);
        });

        EvenementTraite evenement = new EvenementTraite();
        evenement.setEventId(eventId);
        evenement.setType("analysis.completed");
        evenement.setDateTraitement(LocalDateTime.now());
        evenementRepository.save(evenement);
        return true;
    }

    private ProfilErreurs nouveauProfil(String apprenantId, Langue langue, TypeErreur type) {
        ProfilErreurs p = new ProfilErreurs();
        p.setApprenantId(apprenantId);
        p.setLangue(langue);
        p.setTypeErreur(type);
        p.setOccurrences(0);
        return p;
    }
}
