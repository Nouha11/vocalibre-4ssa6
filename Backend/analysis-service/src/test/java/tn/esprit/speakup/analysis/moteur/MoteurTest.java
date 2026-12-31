package tn.esprit.speakup.analysis.moteur;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import tn.esprit.speakup.analysis.model.ErreurLinguistique;

class MoteurTest {

    // Le moteur rend des morceaux : on doit retrouver les mots, sans la ponctuation
    @Test
    void morceauxAssemblesEnMots() {
        List<Mot> mots = MoteurVocal.versMots(new String[]{" B", "on", "jour", ",", " je", " suis"},
                new float[]{0.2f, 0.3f, 0.4f, 0.5f, 0.8f, 1f}, new float[]{0, 0, 0, 0, 0, 0});
        assertEquals(List.of("Bonjour", "je", "suis"), mots.stream().map(Mot::texte).toList());
        assertEquals(0.8, mots.get(1).debut(), 0.001);
        assertEquals(1, mots.get(0).confiance(), 0.001);
    }

    @Test
    void sansFichierAudio_resultatVide() {
        assertTrue(new MoteurVocal("inconnu", "inconnu").ecouter("/etc/passwd", "FR").isEmpty());
        assertTrue(new MoteurVocal("inconnu", "inconnu").ecouter(null, "FR").isEmpty());
    }

    // LanguageTool est un vrai moteur local : pas besoin de mock
    @Test
    void fautesDeGrammaireFrancaisEtAnglais() {
        CorrecteurGrammaire correcteur = new CorrecteurGrammaire();
        ErreurLinguistique fr = correcteur.chercher("Je pense que ils permet de communiquer.", "FR").get(0);
        ErreurLinguistique en = correcteur.chercher("He go to school every day.", "EN").get(0);
        assertEquals("GRAMMAIRE", fr.getType());
        assertEquals("go", en.getExtrait());
        assertEquals("goes", en.getCorrection());
        assertTrue(correcteur.chercher("Il mange une pomme.", "FR").isEmpty());
    }
}
