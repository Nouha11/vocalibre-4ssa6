package tn.esprit.spring.contentservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.spring.contentservice.dto.ParcoursRequest;
import tn.esprit.spring.contentservice.entity.Parcours;
import tn.esprit.spring.contentservice.entity.SujetOral;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.entity.enums.NiveauCECRL;
import tn.esprit.spring.contentservice.exception.BadRequestException;
import tn.esprit.spring.contentservice.exception.ResourceNotFoundException;
import tn.esprit.spring.contentservice.repository.ParcoursRepository;
import tn.esprit.spring.contentservice.repository.SujetOralRepository;

import java.util.ArrayList;
import java.util.List;

/** Regles metier des parcours : des suites ordonnees de sujets. */
@Service
@RequiredArgsConstructor
public class ParcoursService {

    private final ParcoursRepository parcoursRepository;
    private final SujetOralRepository sujetRepository;

    public List<Parcours> lister(Langue langue, NiveauCECRL niveau) {
        return parcoursRepository.findAll().stream()
                .filter(p -> langue == null || p.getLangue() == langue)
                .filter(p -> niveau == null || p.getNiveau() == niveau)
                .toList();
    }

    public Parcours trouver(Long id) {
        return parcoursRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Parcours " + id + " introuvable"));
    }

    @Transactional
    public Parcours creer(ParcoursRequest req) {
        return enregistrer(new Parcours(), req);
    }

    @Transactional
    public Parcours modifier(Long id, ParcoursRequest req) {
        return enregistrer(trouver(id), req);
    }

    @Transactional
    public void supprimer(Long id) {
        parcoursRepository.delete(trouver(id));
    }

    private Parcours enregistrer(Parcours p, ParcoursRequest req) {
        List<SujetOral> sujets = sujetsDuParcours(req); // verifier avant de modifier
        p.setTitre(req.titre());
        p.setDescription(req.description());
        p.setLangue(req.langue());
        p.setNiveau(req.niveau());
        p.setAuteurId(req.auteurId());
        p.getSujets().clear();
        p.getSujets().addAll(sujets);
        return parcoursRepository.save(p);
    }

    /**
     * Regle 1 : chaque sujet doit exister (400).
     * Regle 2 : chaque sujet est dans la langue du parcours (400).
     * On lit les sujets un par un pour garder l'ordre choisi par le formateur :
     * findAllById ne garantit pas l'ordre du resultat.
     */
    private List<SujetOral> sujetsDuParcours(ParcoursRequest req) {
        List<SujetOral> sujets = new ArrayList<>();
        if (req.sujetIds() == null) {
            return sujets;
        }
        for (Long id : req.sujetIds()) {
            SujetOral sujet = sujetRepository.findById(id)
                    .orElseThrow(() -> new BadRequestException("Le sujet " + id + " n'existe pas"));
            if (sujet.getLangue() != req.langue()) {
                throw new BadRequestException("Le sujet " + id + " n'est pas dans la langue du parcours ("
                        + req.langue() + ")");
            }
            sujets.add(sujet);
        }
        return sujets;
    }
}
