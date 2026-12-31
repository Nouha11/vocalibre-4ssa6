package tn.esprit.speakup.analysis.moteur;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.languagetool.JLanguageTool;
import org.languagetool.Languages;
import org.languagetool.rules.Rule;
import org.languagetool.rules.RuleMatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import tn.esprit.speakup.analysis.model.ErreurLinguistique;

/** Cherche les fautes de grammaire dans le texte entendu, avec LanguageTool. */
@Component
public class CorrecteurGrammaire {

    private static final Logger log = LoggerFactory.getLogger(CorrecteurGrammaire.class);
    // La ponctuation, les majuscules et l'orthographe viennent du moteur vocal, pas de l'apprenant
    private static final Set<String> CATEGORIES = Set.of("GRAMMAR", "CAT_GRAMMAIRE");

    private final Map<String, JLanguageTool> outils = new HashMap<>();

    public synchronized List<ErreurLinguistique> chercher(String texte, String langue) {
        if (texte.isBlank()) return List.of();
        try {
            return outils.computeIfAbsent(langue, CorrecteurGrammaire::charger).check(texte).stream()
                    .map(faute -> versErreur(faute, texte))
                    .toList();
        } catch (IOException | RuntimeException e) {
            log.error("Correction grammaticale impossible : {}", e.toString());
            return List.of();
        }
    }

    private static JLanguageTool charger(String langue) {
        JLanguageTool outil = new JLanguageTool(
                Languages.getLanguageForShortCode("EN".equals(langue) ? "en-US" : "fr"));
        for (Rule regle : outil.getAllRules()) {
            if (!CATEGORIES.contains(regle.getCategory().getId().toString())) outil.disableRule(regle.getId());
        }
        return outil;
    }

    private static ErreurLinguistique versErreur(RuleMatch faute, String texte) {
        List<String> propositions = faute.getSuggestedReplacements();
        return new ErreurLinguistique("GRAMMAIRE",
                texte.substring(faute.getFromPos(), faute.getToPos()),
                propositions.isEmpty() ? "" : propositions.get(0),
                faute.getMessage().replaceAll("</?suggestion>", "\""));
    }
}
