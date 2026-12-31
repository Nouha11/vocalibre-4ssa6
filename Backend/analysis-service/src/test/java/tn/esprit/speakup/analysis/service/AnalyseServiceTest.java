package tn.esprit.speakup.analysis.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import tn.esprit.speakup.analysis.dto.ErreurDto;
import tn.esprit.speakup.analysis.model.ErreurLinguistique;
import tn.esprit.speakup.analysis.model.RapportAnalyse;
import tn.esprit.speakup.analysis.model.ScoreCriteres;
import tn.esprit.speakup.analysis.moteur.CorrecteurGrammaire;
import tn.esprit.speakup.analysis.moteur.Ecoute;
import tn.esprit.speakup.analysis.moteur.Mot;
import tn.esprit.speakup.analysis.moteur.MoteurVocal;
import tn.esprit.speakup.analysis.producer.AnalysisCompletedProducer;
import tn.esprit.speakup.analysis.repository.RapportAnalyseRepository;

// Test unitaire : MongoDB et RabbitMQ sont remplacés par des mocks
@ExtendWith(MockitoExtension.class)
class AnalyseServiceTest {

    @Mock RapportAnalyseRepository repository;
    @Mock AnalysisCompletedProducer producer;
    @Mock MoteurVocal moteurVocal; // par defaut : Optional vide, donc analyse simulee
    @Mock CorrecteurGrammaire correcteur;
    @InjectMocks AnalyseService service;

    @Test
    void analyse_sauvegardePuisPublie_scoresEntre40et95() {
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        RapportAnalyse r = service.analyser(1L, "sarra", 1L, "FR", "B1", "a.wav", 60);

        var s = r.getScores();
        for (int v : new int[]{s.getPrononciation(), s.getFluidite(), s.getIntonation(),
                s.getLexique(), s.getGrammaire(), s.getCoherence()}) {
            assertTrue(v >= 40 && v <= 95, "score hors bornes : " + v);
        }
        assertNotNull(r.getNiveauEstimeCECRL());
        assertEquals(r.getErreurs().size(), r.getErreursParType().size());
        verify(producer).publier(r); // publication APRES le save
    }

    // Avec un vrai enregistrement : le texte, la faute et les scores viennent de l'audio
    @Test
    void analyseReelle_utiliseLeTexteEntendu() {
        List<Mot> mots = List.of(new Mot("il", 0, 0.2, 0.9), new Mot("mange", 0.4, 0.8, 0.2),
                new Mot("car", 3.5, 3.7, 0.9), new Mot("il", 3.9, 4, 0.9), new Mot("a", 4.1, 4.1, 0.9),
                new Mot("faim", 4.2, 4.5, 0.9));
        when(moteurVocal.ecouter("a.wav", "FR"))
                .thenReturn(Optional.of(new Ecoute("Il mange car il a faim", mots, new float[16000], 16000)));
        when(correcteur.chercher("Il mange car il a faim", "FR"))
                .thenReturn(List.of(new ErreurLinguistique("GRAMMAIRE", "a", "b", "regle")));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        RapportAnalyse r = service.analyser(3L, "sarra", 1L, "FR", "B1", "a.wav", 5);

        assertEquals("Il mange car il a faim", r.getTranscription().getTexte());
        assertEquals(MoteurVocal.NOM, r.getTranscription().getModeleSTT());
        assertEquals(80, r.getTranscription().getDebitMotsParMinute()); // 6 mots en 4,5 s
        assertEquals(1, r.getTranscription().getNbPauses());
        assertEquals(Map.of("GRAMMAIRE", 1, "PRONONCIATION", 1, "FLUIDITE", 1), r.getErreursParType());
        verify(producer).publier(r);
    }

    @Test
    void silence_scoresAZero() {
        when(moteurVocal.ecouter("a.wav", "FR"))
                .thenReturn(Optional.of(new Ecoute("", List.of(), new float[16000], 16000)));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        RapportAnalyse r = service.analyser(4L, "sarra", 1L, "FR", "B1", "a.wav", 5);

        assertEquals(new ScoreCriteres(0, 0, 0, 0, 0, 0), r.getScores());
        assertEquals(1, r.getConseils().size());
    }

    @Test
    void memeEnregistrement_memesScores() {
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        RapportAnalyse a = service.analyser(42L, "x", 1L, "FR", "B1", "a.wav", 60);
        RapportAnalyse b = service.analyser(42L, "y", 2L, "EN", "C1", "a.wav", 30);

        assertEquals(a.getScores(), b.getScores());
        assertEquals(a.getErreursParType(), b.getErreursParType());
    }

    @Test
    void dejaAnalyse_ignore_sansPublier() {
        when(repository.existsByEnregistrementId(7L)).thenReturn(true);

        assertNull(service.analyser(7L, "sarra", 1L, "FR", "B1", "a.wav", 60));
        verify(repository, never()).save(any());
        verifyNoInteractions(producer);
    }

    @Test
    void erreursRecurrentes_sommeParLangueEtType_trieesDecroissant() {
        RapportAnalyse r1 = RapportAnalyse.builder().langue("FR")
                .erreursParType(Map.of("GRAMMAIRE", 3, "LEXIQUE", 1)).build();
        RapportAnalyse r2 = RapportAnalyse.builder().langue("FR")
                .erreursParType(Map.of("GRAMMAIRE", 2)).build();
        RapportAnalyse r3 = RapportAnalyse.builder().langue("EN")
                .erreursParType(Map.of("GRAMMAIRE", 4)).build();
        when(repository.findByApprenantIdOrderByDateAnalyseDesc("sarra")).thenReturn(List.of(r1, r2, r3));

        List<ErreurDto> erreurs = service.erreursRecurrentes("sarra");

        assertEquals(List.of(
                new ErreurDto("FR", "GRAMMAIRE", 5),
                new ErreurDto("EN", "GRAMMAIRE", 4),
                new ErreurDto("FR", "LEXIQUE", 1)), erreurs);
    }
}
