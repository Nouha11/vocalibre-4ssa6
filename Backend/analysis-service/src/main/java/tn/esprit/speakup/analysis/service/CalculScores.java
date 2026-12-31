package tn.esprit.speakup.analysis.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import tn.esprit.speakup.analysis.moteur.Ecoute;
import tn.esprit.speakup.analysis.moteur.Mot;

/**
 * Transforme ce que le moteur a entendu en mesures, puis en scores sur 100.
 * Ces scores sont une estimation automatique : la note du formateur reste la reference.
 */
public final class CalculScores {

    static final double PAUSE = 0.8;            // silence, en secondes, compte comme une pause
    static final double LONGUE_PAUSE = 2;       // hesitation visible
    static final double MOT_PEU_CLAIR = 0.40;   // confiance sous laquelle un mot est mal prononce
    private static final int MOTS_ATTENDUS = 40; // en dessous, la reponse est trop courte pour etre bien notee

    // Mots qui relient les idees (coherence du discours)
    private static final Map<String, List<String>> CONNECTEURS = Map.of(
            "FR", List.of("parce que", "parce qu'", "car", "donc", "mais", "cependant", "pourtant", "ensuite",
                    "puis", "enfin", "d'abord", "premièrement", "deuxièmement", "par exemple", "en effet",
                    "de plus", "en conclusion", "pour conclure", "alors", "ainsi", "par contre", "en revanche",
                    "c'est pourquoi", "malgré", "bien que", "d'une part", "d'autre part", "à mon avis"),
            "EN", List.of("because", "so", "but", "however", "therefore", "then", "finally", "first", "firstly",
                    "second", "secondly", "for example", "for instance", "moreover", "in addition", "although",
                    "though", "in conclusion", "to conclude", "on the other hand", "while", "whereas",
                    "in my opinion", "as a result", "besides", "also"));

    private CalculScores() {
    }

    // ---------- mesures ----------

    /** Vitesse de parole, entre le premier et le dernier mot. */
    public static int motsParMinute(List<Mot> mots) {
        if (mots.size() < 2) return 0;
        double duree = mots.get(mots.size() - 1).fin() - mots.get(0).debut();
        return duree < 1 ? 0 : (int) Math.round(mots.size() * 60 / duree);
    }

    /** Nombre de silences d'au moins "secondes" entre deux mots. */
    public static int pauses(List<Mot> mots, double secondes) {
        int n = 0;
        for (int i = 1; i < mots.size(); i++) {
            if (mots.get(i).debut() - mots.get(i - 1).fin() >= secondes) n++;
        }
        return n;
    }

    /** Mots que le moteur a mal compris : prononciation a revoir. */
    public static List<Mot> motsPeuClairs(List<Mot> mots) {
        return mots.stream().filter(m -> m.texte().length() > 2 && m.confiance() < MOT_PEU_CLAIR).toList();
    }

    /** Mots de contenu (5 lettres ou plus) dits au moins 4 fois et trop frequents. */
    public static Map<String, Integer> repetitions(List<Mot> mots) {
        Map<String, Integer> total = new LinkedHashMap<>();
        for (Mot m : mots) {
            if (m.texte().length() >= 5) total.merge(m.texte().toLowerCase(Locale.ROOT), 1, Integer::sum);
        }
        total.values().removeIf(n -> n < 4 || n * 25 < mots.size());
        return total;
    }

    /** Connecteurs differents presents dans le texte. */
    public static List<String> connecteurs(String texte, String langue) {
        String t = " " + texte.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}']+", " ") + " ";
        return CONNECTEURS.getOrDefault(langue, List.of()).stream()
                .filter(c -> t.contains(" " + c + (c.endsWith("'") ? "" : " ")))
                .toList();
    }

    /** Variation de la hauteur de la voix, en demi-tons : 0 = voix monotone. */
    public static double variationVoix(Ecoute ecoute) {
        List<Double> hauteurs = new ArrayList<>();
        int fenetre = ecoute.frequence() * 40 / 1000; // 40 ms
        for (int debut = 0; debut + 2 * fenetre < ecoute.son().length; debut += fenetre) {
            double f = hauteur(ecoute.son(), debut, fenetre, ecoute.frequence());
            if (f > 0) hauteurs.add(12 * Math.log(f / 100) / Math.log(2)); // hertz -> demi-tons
        }
        if (hauteurs.size() < 10) return 0;
        // ecart entre les 10 % les plus graves et les 10 % les plus aigus : ignore les mesures aberrantes
        double[] t = hauteurs.stream().mapToDouble(Double::doubleValue).sorted().toArray();
        return t[t.length * 9 / 10] - t[t.length / 10];
    }

    /** Hauteur de la voix en hertz (autocorrelation), 0 si la fenetre ne contient pas de voix. */
    private static double hauteur(float[] son, int debut, int n, int frequence) {
        double energie = 0;
        for (int i = debut; i < debut + n; i++) energie += son[i] * son[i];
        if (energie / n < 1e-4) return 0; // silence

        // voix humaine : 75 a 400 Hz. On compare le son avec lui-meme, decale de plus en plus
        int min = frequence / 400, max = frequence / 75;
        double[] ressemblance = new double[max + 2];
        double meilleure = 0;
        for (int decalage = min; decalage <= max; decalage++) {
            double somme = 0, energie2 = 0;
            for (int i = debut; i < debut + n; i++) {
                somme += son[i] * son[i + decalage];
                energie2 += son[i + decalage] * son[i + decalage];
            }
            ressemblance[decalage] = somme / Math.sqrt(energie * energie2 + 1e-12);
            meilleure = Math.max(meilleure, ressemblance[decalage]);
        }
        if (meilleure < 0.75) return 0; // bruit ou consonne : pas de hauteur
        // le premier sommet, pas le plus haut : sinon on trouve parfois une voix deux fois trop grave
        for (int d = min + 1; d <= max; d++) {
            if (ressemblance[d] >= 0.9 * meilleure
                    && ressemblance[d] >= ressemblance[d - 1] && ressemblance[d] >= ressemblance[d + 1]) {
                return (double) frequence / d;
            }
        }
        return 0;
    }

    // ---------- scores sur 100 ----------

    /** Confiance moyenne du moteur : 0,30 (incomprehensible) -> 0, 0,80 (tres clair) -> 100. */
    public static int prononciation(List<Mot> mots) {
        double confiance = mots.stream().mapToDouble(Mot::confiance).average().orElse(0);
        return limiter(echelle(confiance, 0.30, 0.80), mots);
    }

    /** Vitesse ideale : 110 a 190 mots par minute. Chaque pause en trop fait perdre des points. */
    public static int fluidite(List<Mot> mots) {
        int vitesse = motsParMinute(mots);
        double score = vitesse < 110 ? echelle(vitesse, 30, 110)
                : vitesse > 190 ? 100 - (vitesse - 190) * 0.7 : 100;
        // une pause tous les 12 mots est naturelle (fin de phrase)
        int enTrop = Math.max(0, pauses(mots, PAUSE) - mots.size() / 12);
        return limiter(score - 4 * enTrop - 6 * pauses(mots, LONGUE_PAUSE), mots);
    }

    /** Voix monotone (1 demi-ton) -> 20, voix expressive (9 demi-tons) -> 100. */
    public static int intonation(Ecoute ecoute) {
        return limiter(20 + 0.8 * echelle(variationVoix(ecoute), 1, 9), ecoute.mots());
    }

    /** Richesse du vocabulaire : mots differents / racine du nombre de mots (indice de Guiraud). */
    public static int lexique(List<Mot> mots) {
        if (mots.isEmpty()) return 0;
        Set<String> differents = new HashSet<>();
        mots.forEach(m -> differents.add(m.texte().toLowerCase(Locale.ROOT)));
        double indice = differents.size() / Math.sqrt(mots.size());
        return limiter(echelle(indice, 2, 7.5) - 5 * repetitions(mots).size(), mots);
    }

    /** Une faute tous les 100 mots fait perdre 8 points. */
    public static int grammaire(int fautes, List<Mot> mots) {
        return limiter(mots.isEmpty() ? 0 : 100 - 8.0 * fautes * 100 / Math.max(mots.size(), MOTS_ATTENDUS), mots);
    }

    /** 40 points de base, puis 10 points par connecteur different. */
    public static int coherence(String texte, String langue, List<Mot> mots) {
        return limiter(40 + 10 * connecteurs(texte, langue).size(), mots);
    }

    /** Reponse trop courte : le score est reduit, sinon dire trois mots suffirait pour avoir 100. */
    private static int limiter(double score, List<Mot> mots) {
        double part = Math.min(1, (double) mots.size() / MOTS_ATTENDUS);
        return (int) Math.round(Math.max(0, Math.min(100, score)) * part);
    }

    private static double echelle(double valeur, double min, double max) {
        return Math.max(0, Math.min(100, 100 * (valeur - min) / (max - min)));
    }
}
