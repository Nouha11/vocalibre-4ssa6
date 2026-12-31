package tn.esprit.spring.contentservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.spring.contentservice.client.AnalysisClient;
import tn.esprit.spring.contentservice.dto.ErreurDto;
import tn.esprit.spring.contentservice.dto.Recommandation;
import tn.esprit.spring.contentservice.entity.SujetOral;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.repository.SujetOralRepository;

import java.util.Comparator;
import java.util.List;

/** Moteur de recommandation a regles : erreurs de l'apprenant x competences ciblees par les sujets. */
@Service
@RequiredArgsConstructor
public class RecommandationService {

    private static final int MAX_RECOMMANDATIONS = 5;

    private final AnalysisClient analysisClient;
    private final SujetOralRepository sujetRepository;
    private final AccesApprenant acces;

    public List<Recommandation> recommander(String apprenantId, Langue langue) {
        acces.verifier(apprenantId);
        // Appel synchrone vers analysis ; si analysis est arrete -> repli sur la copie locale
        List<ErreurDto> erreurs = analysisClient.erreursApprenant(apprenantId);
        List<SujetOral> sujets = sujetRepository.findAll();
        return erreurs.stream()
                .filter(e -> langue == null || e.langue() == langue)
                .sorted(Comparator.comparingInt(ErreurDto::occurrences).reversed())
                .flatMap(e -> sujets.stream()
                        .filter(s -> s.getLangue() == e.langue()
                                && s.getCompetencesCiblees().contains(e.typeErreur()))
                        .map(s -> new Recommandation(e.typeErreur(), e.occurrences(), s)))
                .limit(MAX_RECOMMANDATIONS)
                .toList();
    }
}
