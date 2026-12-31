package tn.esprit.speakup.analysis.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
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
import tn.esprit.speakup.analysis.moteur.CorrecteurGrammaire;
import tn.esprit.speakup.analysis.moteur.Ecoute;
import tn.esprit.speakup.analysis.moteur.Mot;
import tn.esprit.speakup.analysis.moteur.MoteurVocal;
import tn.esprit.speakup.analysis.producer.AnalysisCompletedProducer;
import tn.esprit.speakup.analysis.repository.RapportAnalyseRepository;

/**
 * Pipeline d'analyse : ecouter le fichier audio, chercher les fautes, calculer les scores.
 * Sans fichier audio (ex. test Postman) ou sans moteur vocal (service lance hors de Docker), l'analyse est
 * SIMULEE a partir de enregistrementId, et le rapport le dit : transcription.modeleSTT = "simulation".
 */
@Service
@RequiredArgsConstructor
public class AnalyseService {

    private static final Logger log = LoggerFactory.getLogger(AnalyseService.class);
    private static final String[] CRITERES =
            {"PRONONCIATION", "FLUIDITE", "INTONATION", "LEXIQUE", "GRAMMAIRE", "COHERENCE"};

    private final RapportAnalyseRepository repository;
    private final AnalysisCompletedProducer producer;
    private final MoteurVocal moteurVocal;
    private final CorrecteurGrammaire correcteur;

    /** audio.received : analyse un enregistrement, sauvegarde le rapport, publie analysis.completed. */
    public RapportAnalyse analyser(Long enregistrementId, String apprenantId, Long sujetId, String langue,
                                   String niveauSujet, String cheminStockage, int dureeSecondes) {
        if (repository.existsByEnregistrementId(enregistrementId)) {
            log.info("Enregistrement {} deja analyse : audio.received ignore", enregistrementId);
            return null; // message recu deux fois
        }
        long debut = System.currentTimeMillis();

        // 1. Ecouter l'audio et calculer les resultats
        RapportAnalyse rapport = moteurVocal.ecouter(cheminStockage, langue)
                .map(ecoute -> analyseReelle(ecoute, langue))
                .orElseGet(() -> analyseSimulee(enregistrementId, dureeSecondes));

        // 2. Completer le rapport
        ScoreCriteres s = rapport.getScores();
        int[] valeurs = {s.getPrononciation(), s.getFluidite(), s.getIntonation(),
                s.getLexique(), s.getGrammaire(), s.getCoherence()};
        rapport.setEnregistrementId(enregistrementId);
        rapport.setApprenantId(apprenantId);
        rapport.setSujetId(sujetId);
        rapport.setLangue(langue);
        rapport.setNiveauSujet(niveauSujet);
        rapport.setNiveauEstimeCECRL(niveauDepuis(Arrays.stream(valeurs).average().orElse(0), nombreMots(rapport)));
        rapport.setConseils(List.of(new ConseilFeedback(rapport.getTranscription().getTexte().isBlank()
                ? "Aucune parole entendue : vérifiez votre micro et recommencez."
                : "Travaillez en priorite : " + CRITERES[indiceMin(valeurs)].toLowerCase())));
        rapport.setDateAnalyse(LocalDateTime.now());
        rapport.setDureeTraitementMs(System.currentTimeMillis() - debut);

        // 3. Sauvegarde puis publication (apres le save, regle de l'atelier)
        RapportAnalyse saved = repository.save(rapport);
        producer.publier(saved);
        return saved;
    }

    /** Analyse reelle : les scores viennent de ce que le moteur vocal a entendu. */
    private RapportAnalyse analyseReelle(Ecoute ecoute, String langue) {
        List<Mot> mots = ecoute.mots();
        String texte = ecoute.texte();

        List<ErreurLinguistique> erreurs = new ArrayList<>(correcteur.chercher(texte, langue));
        int fautes = erreurs.size();
        ScoreCriteres scores = new ScoreCriteres(
                CalculScores.prononciation(mots),
                CalculScores.fluidite(mots),
                CalculScores.intonation(ecoute),
                CalculScores.lexique(mots),
                CalculScores.grammaire(fautes, mots),
                CalculScores.coherence(texte, langue, mots));

        // Les autres erreurs relevees, avec l'extrait concerne (correction vide : rien a remplacer)
        for (Mot m : CalculScores.motsPeuClairs(mots)) {
            erreurs.add(new ErreurLinguistique("PRONONCIATION", m.texte(), "", "Mot peu clair, à répéter"));
        }
        CalculScores.repetitions(mots).forEach((mot, nombre) -> erreurs.add(
                new ErreurLinguistique("LEXIQUE", mot, "", "Mot répété " + nombre + " fois, cherchez un synonyme")));
        int hesitations = CalculScores.pauses(mots, CalculScores.LONGUE_PAUSE);
        if (hesitations > 0) {
            erreurs.add(new ErreurLinguistique("FLUIDITE", hesitations + " longue(s) pause(s)", "",
                    "Silence de plus de 2 secondes entre deux mots"));
        }
        if (!mots.isEmpty() && CalculScores.connecteurs(texte, langue).isEmpty()) {
            erreurs.add(new ErreurLinguistique("COHERENCE", "Aucun mot de liaison", "",
                    "Reliez vos idées : " + ("EN".equals(langue) ? "because, however..." : "parce que, cependant...")));
        }

        Map<String, Integer> erreursParType = new LinkedHashMap<>();
        erreurs.forEach(e -> erreursParType.merge(e.getType(), 1, Integer::sum));

        return RapportAnalyse.builder()
                .transcription(new Transcription(texte, MoteurVocal.NOM, CalculScores.motsParMinute(mots),
                        CalculScores.pauses(mots, CalculScores.PAUSE)))
                .scores(scores)
                .erreurs(erreurs)
                .erreursParType(erreursParType)
                .build();
    }

    /** Repli : scores simules 0-100, reproductibles (meme enregistrement = memes resultats). */
    private RapportAnalyse analyseSimulee(Long enregistrementId, int dureeSecondes) {
        log.warn("Enregistrement {} : analyse SIMULEE (pas d'audio ou pas de moteur vocal)", enregistrementId);
        Random r = new Random(enregistrementId);
        ScoreCriteres scores = new ScoreCriteres(score(r), score(r), score(r), score(r), score(r), score(r));
        int[] valeurs = {scores.getPrononciation(), scores.getFluidite(), scores.getIntonation(),
                scores.getLexique(), scores.getGrammaire(), scores.getCoherence()};

        // Plus un critere est faible, plus il y a d'erreurs (1 erreur par tranche de 10 points sous 100)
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
        return RapportAnalyse.builder()
                .transcription(new Transcription("(transcription simulee)", "simulation", 90 + r.nextInt(60),
                        Math.max(1, dureeSecondes / 15)))
                .scores(scores)
                .erreurs(erreurs)
                .erreursParType(erreursParType)
                .build();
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

    private static int nombreMots(RapportAnalyse rapport) {
        return rapport.getTranscription().getTexte().split("\\s+").length;
    }

    /** Moins de 80 mots : reponse trop courte pour prouver un niveau C1 ou C2, on s'arrete a B2. */
    private String niveauDepuis(double moyenne, int mots) {
        if (moyenne >= 72 && mots < 80) return "B2";
        if (moyenne < 50) return "A2";
        if (moyenne < 60) return "B1";
        if (moyenne < 72) return "B2";
        if (moyenne < 85) return "C1";
        return "C2";
    }
}
