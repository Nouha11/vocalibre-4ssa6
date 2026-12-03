package tn.esprit.speakup.analysis.client;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Set;

// Reponse de repli quand content-service est indisponible :
// l'analyse continue, mais sans le critere "coherence avec le sujet".
@Component
public class ContentClientFallback implements ContentClient {

    @Override
    public SujetDTO getSujet(Long id) {
        SujetDTO sujet = new SujetDTO();
        sujet.setId(id);
        sujet.setIntitule("Sujet indisponible (content-service hors ligne)");
        sujet.setRelances(List.of());
        sujet.setCompetencesCiblees(Set.of());
        return sujet;
    }
}