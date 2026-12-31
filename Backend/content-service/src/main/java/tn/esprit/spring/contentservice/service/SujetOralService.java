package tn.esprit.spring.contentservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.spring.contentservice.entity.SujetOral;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.entity.enums.NiveauCECRL;
import tn.esprit.spring.contentservice.entity.enums.TypeTache;
import tn.esprit.spring.contentservice.exception.ConflictException;
import tn.esprit.spring.contentservice.exception.ResourceNotFoundException;
import tn.esprit.spring.contentservice.repository.ParcoursRepository;
import tn.esprit.spring.contentservice.repository.SujetOralRepository;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Regles metier de la banque de sujets d'oral. */
@Service
@RequiredArgsConstructor
public class SujetOralService {

    private final SujetOralRepository sujetRepository;
    private final ParcoursRepository parcoursRepository;

    /** Un critere null n'est pas applique. */
    public List<SujetOral> rechercher(Langue langue, NiveauCECRL niveau, TypeTache type) {
        return sujetRepository.findAll().stream()
                .filter(s -> langue == null || s.getLangue() == langue)
                .filter(s -> niveau == null || s.getNiveau() == niveau)
                .filter(s -> type == null || s.getTypeTache() == type)
                .toList();
    }

    public SujetOral trouver(Long id) {
        return sujetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sujet " + id + " introuvable"));
    }

    /** Tirage au sort parmi les sujets qui respectent les criteres (epreuve blanche d'exam-service). */
    public SujetOral tirerAuSort(Langue langue, NiveauCECRL niveau, TypeTache type) {
        List<SujetOral> candidats = rechercher(langue, niveau, type);
        if (candidats.isEmpty()) {
            throw new ResourceNotFoundException("Aucun sujet ne correspond a ces criteres");
        }
        return candidats.get(ThreadLocalRandom.current().nextInt(candidats.size()));
    }

    @Transactional
    public SujetOral creer(SujetOral sujet) {
        sujet.setId(null); // l'id est toujours genere par la base
        return sujetRepository.save(sujet);
    }

    @Transactional
    public SujetOral modifier(Long id, SujetOral sujet) {
        trouver(id); // 404 si le sujet n'existe pas
        sujet.setId(id);
        return sujetRepository.save(sujet);
    }

    /** Regle : un sujet utilise dans un parcours ne peut pas etre supprime (409). */
    @Transactional
    public void supprimer(Long id) {
        SujetOral sujet = trouver(id);
        if (parcoursRepository.existsBySujetsId(id)) {
            throw new ConflictException("Sujet " + id + " utilise dans un parcours");
        }
        sujetRepository.delete(sujet);
    }
}
