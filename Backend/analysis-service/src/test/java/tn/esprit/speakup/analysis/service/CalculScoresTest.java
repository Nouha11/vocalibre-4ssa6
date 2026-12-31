package tn.esprit.speakup.analysis.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import tn.esprit.speakup.analysis.moteur.Ecoute;
import tn.esprit.speakup.analysis.moteur.Mot;

class CalculScoresTest {

    // n mots differents, un mot toutes les "ecart" secondes
    private static List<Mot> mots(int n, double ecart, double confiance) {
        List<Mot> mots = new ArrayList<>();
        for (int i = 0; i < n; i++) mots.add(new Mot("mot" + i, i * ecart, i * ecart + 0.2, confiance));
        return mots;
    }

    // Une voix de "debut" a "fin" hertz pendant 2 secondes
    private static float[] voix(double debut, double fin) {
        float[] son = new float[32000];
        double phase = 0;
        for (int i = 0; i < son.length; i++) {
            phase += 2 * Math.PI * (debut + (fin - debut) * i / son.length) / 16000;
            son[i] = (float) (0.5 * Math.sin(phase));
        }
        return son;
    }

    @Test
    void prononciation_dependDeLaConfiance() {
        assertEquals(100, CalculScores.prononciation(mots(50, 0.4, 0.85)));
        assertEquals(50, CalculScores.prononciation(mots(50, 0.4, 0.55)));
        assertEquals(0, CalculScores.prononciation(mots(50, 0.4, 0.2)));
    }

    @Test
    void fluidite_baisseSiLentOuHesitant() {
        int normal = CalculScores.fluidite(mots(50, 0.4, 0.8));   // environ 150 mots par minute
        int lent = CalculScores.fluidite(mots(50, 0.9, 0.8));     // environ 65 mots par minute
        int hesitant = CalculScores.fluidite(mots(50, 2.5, 0.8)); // un long silence apres chaque mot
        assertEquals(100, normal);
        assertTrue(lent < normal && hesitant < lent, lent + " / " + hesitant);
    }

    @Test
    void intonation_voixMonotoneMoinsBienNotee() {
        int monotone = CalculScores.intonation(new Ecoute("", mots(50, 0.4, 0.8), voix(150, 151), 16000));
        int expressive = CalculScores.intonation(new Ecoute("", mots(50, 0.4, 0.8), voix(120, 220), 16000));
        assertTrue(monotone <= 25, "monotone : " + monotone);
        assertTrue(expressive >= 80, "expressive : " + expressive);
    }

    @Test
    void coherence_compteLesMotsDeLiaison() {
        assertEquals(List.of("parce qu'", "mais"),
                CalculScores.connecteurs("Je reste, parce qu'il pleut, mais je sors demain.", "FR"));
        assertEquals(60, CalculScores.coherence("I stay because it rains, however I like it", "EN", mots(50, 0.4, 0.8)));
    }

    @Test
    void reponseTropCourte_scoreReduit() {
        assertEquals(25, CalculScores.prononciation(mots(10, 0.4, 0.9)));
        assertEquals(0, CalculScores.lexique(List.of()));
    }

    @Test
    void repetitions_motDeContenuTropFrequent() {
        List<Mot> mots = new ArrayList<>(mots(20, 0.4, 0.8));
        for (int i = 0; i < 4; i++) mots.add(new Mot("Important", 10 + i, 10.2 + i, 0.8));
        assertEquals(java.util.Map.of("important", 4), CalculScores.repetitions(mots));
    }
}
