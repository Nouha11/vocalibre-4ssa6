package tn.esprit.speakup.analysis.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import tn.esprit.speakup.analysis.dto.ErreurDto;
import tn.esprit.speakup.analysis.model.ConseilFeedback;
import tn.esprit.speakup.analysis.model.ErreurLinguistique;
import tn.esprit.speakup.analysis.model.RapportAnalyse;
import tn.esprit.speakup.analysis.model.ScoreCriteres;
import tn.esprit.speakup.analysis.model.Transcription;
import tn.esprit.speakup.analysis.producer.AnalysisCompletedProducer;
import tn.esprit.speakup.analysis.repository.RapportAnalyseRepository;

/**
 * Pipeline d'analyse. Pas de vrai moteur IA (Whisper) dans le mini-projet : les scores sont SIMULES
 * de facon deterministe a partir de enregistrementId (meme enregistrement = memes resultats).
 */
@Service
@RequiredArgsConstructor
public class AnalyseService {

    private static final Logger log = LoggerFactory.getLogger(AnalyseService.class);
    private static final String[] CRITERES =
            {"PRONONCIATION", "FLUIDITE", "INTONATION", "LEXIQUE", "GRAMMAIRE", "COHERENCE"};

    private final RapportAnalyseRepository repository;
    private final AnalysisCompletedProducer producer;

    /** audio.received : analyse un enregistrement, sauvegarde le rapport, publie analysis.completed. */
    public RapportAnalyse analyser(Long enregistrementId, String apprenantId, Long sujetId,
                                   String langue, String niveauSujet, int dureeSecondes) {
        if (repository.existsByEnregistrementId(enregistrementId)) {
            log.info("Enregistrement {} deja analyse : audio.received ignore", enregistrementId);
            return null; // message recu deux fois
        }
        long debut = System.currentTimeMillis();

        // 1. Scores simules 0-100, reproductibles (graine = enregistrementId)
        Random r = new Random(enregistrementId);
        ScoreCriteres scores = new ScoreCriteres(score(r), score(r), score(r), score(r), score(r), score(r));
        int[] valeurs = {scores.getPrononciation(), scores.getFluidite(), scores.getIntonation(),
                scores.getLexique(), scores.getGrammaire(), scores.getCoherence()};

        // 2. Erreurs : plus un critere est faible, plus il y a d'erreurs (1 erreur par tranche de 10 points sous 100)
        Map<String, Integer> erreursParType = new LinkedHashMap<>();
        List<ErreurLinguistique> erreurs = new ArrayList<>();
        for (int i = 0; i < CRITERES.length; i++) {
            int nombre = (100 - valeurs[i]) / 10;
            if (nombre > 0) {
                erreursParType.put(CRITERES[i], nombre);
                erreurs.add(new ErreurLinguistique(CRITERES[i], "(extrait simule)", "(correction simulee)",
                        "Erreur de type " + CRITERES[i].toLowerCase()));
            }
        }

        double moyenne = (valeurs[0] + valeurs[1] + valeurs[2] + valeurs[3] + valeurs[4] + valeurs[5]) / 6.0;
        String critereFaible = CRITERES[indiceMin(valeurs)];

        RapportAnalyse rapport = RapportAnalyse.builder()
                .enregistrementId(enregistrementId)
                .apprenantId(apprenantId)
                .sujetId(sujetId)
                .langue(langue)
                .niveauSujet(niveauSujet)
                .niveauEstimeCECRL(niveauDepuis(moyenne))
                .dateAnalyse(LocalDateTime.now())
                .transcription(new Transcription("(transcription simulee)", "simulation", 90 + r.nextInt(60),
                        Math.max(1, dureeSecondes / 15)))
                .scores(scores)
                .erreurs(erreurs)
                .conseils(List.of(new ConseilFeedback("Travaillez en priorite : " + critereFaible.toLowerCase())))
                .erreursParType(erreursParType)
                .build();
        rapport.setDureeTraitementMs(System.currentTimeMillis() - debut);

        // 3. Sauvegarde puis publication (apres le save, regle de l'atelier)
        RapportAnalyse saved = repository.save(rapport);
        producer.publier(saved);
        return saved;
    }

    /** Erreurs recurrentes d'un apprenant : somme de erreursParType sur toutes ses analyses. */
    public List<ErreurDto> erreursRecurrentes(String apprenantId) {
        Map<String, Integer> total = new LinkedHashMap<>(); // cle "langue|type"
        for (RapportAnalyse rapport : repository.findByApprenantIdOrderByDateAnalyseDesc(apprenantId)) {
            if (rapport.getErreursParType() == null) continue;
            rapport.getErreursParType().forEach((type, nombre) ->
                    total.merge(rapport.getLangue() + "|" + type, nombre, Integer::sum));
        }
        return total.entrySet().stream()
                .map(e -> {
                    String[] cle = e.getKey().split("\\|");
                    return new ErreurDto(cle[0], cle[1], e.getValue());
                })
                .sorted(Comparator.comparingInt(ErreurDto::occurrences).reversed())
                .toList();
    }

    // ---------- outils ----------

    private int score(Random r) {
        return 40 + r.nextInt(56); // 40..95
    }

    private int indiceMin(int[] t) {
        int min = 0;
        for (int i = 1; i < t.length; i++) if (t[i] < t[min]) min = i;
        return min;
    }

    private String niveauDepuis(double moyenne) {
        if (moyenne < 50) return "A2";
        if (moyenne < 60) return "B1";
        if (moyenne < 72) return "B2";
        if (moyenne < 85) return "C1";
        return "C2";
    }
}
