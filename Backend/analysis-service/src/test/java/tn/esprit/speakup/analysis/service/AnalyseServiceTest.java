package tn.esprit.speakup.analysis.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import tn.esprit.speakup.analysis.dto.ErreurDto;
import tn.esprit.speakup.analysis.model.RapportAnalyse;
import tn.esprit.speakup.analysis.producer.AnalysisCompletedProducer;
import tn.esprit.speakup.analysis.repository.RapportAnalyseRepository;

// Test unitaire : MongoDB et RabbitMQ sont remplacés par des mocks
@ExtendWith(MockitoExtension.class)
class AnalyseServiceTest {

    @Mock RapportAnalyseRepository repository;
    @Mock AnalysisCompletedProducer producer;
    @InjectMocks AnalyseService service;

    @Test
    void analyse_sauvegardePuisPublie_scoresEntre40et95() {
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        RapportAnalyse r = service.analyser(1L, "sarra", 1L, "FR", "B1", 60);

        var s = r.getScores();
        for (int v : new int[]{s.getPrononciation(), s.getFluidite(), s.getIntonation(),
                s.getLexique(), s.getGrammaire(), s.getCoherence()}) {
            assertTrue(v >= 40 && v <= 95, "score hors bornes : " + v);
        }
        assertNotNull(r.getNiveauEstimeCECRL());
        assertEquals(r.getErreurs().size(), r.getErreursParType().size());
        verify(producer).publier(r); // publication APRES le save
    }

    @Test
    void memeEnregistrement_memesScores() {
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        RapportAnalyse a = service.analyser(42L, "x", 1L, "FR", "B1", 60);
        RapportAnalyse b = service.analyser(42L, "y", 2L, "EN", "C1", 30);

        assertEquals(a.getScores(), b.getScores());
        assertEquals(a.getErreursParType(), b.getErreursParType());
    }

    @Test
    void dejaAnalyse_ignore_sansPublier() {
        when(repository.existsByEnregistrementId(7L)).thenReturn(true);

        assertNull(service.analyser(7L, "sarra", 1L, "FR", "B1", 60));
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
