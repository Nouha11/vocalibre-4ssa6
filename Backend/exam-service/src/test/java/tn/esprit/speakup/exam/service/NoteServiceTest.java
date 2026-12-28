package tn.esprit.speakup.exam.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import feign.RetryableException;
import tn.esprit.speakup.exam.client.FeedbackClient;
import tn.esprit.speakup.exam.dto.CorrectionDto;
import tn.esprit.speakup.exam.dto.SessionDto;
import tn.esprit.speakup.exam.exception.ConflictException;
import tn.esprit.speakup.exam.exception.ServiceIndisponibleException;
import tn.esprit.speakup.exam.model.AnalyseRecue;
import tn.esprit.speakup.exam.model.EtapeSession;
import tn.esprit.speakup.exam.model.SessionExamen;
import tn.esprit.speakup.exam.model.enums.Langue;
import tn.esprit.speakup.exam.model.enums.StatutSession;
import tn.esprit.speakup.exam.producer.ExamGradedProducer;
import tn.esprit.speakup.exam.repository.AnalyseRecueRepository;
import tn.esprit.speakup.exam.repository.EtapeSessionRepository;
import tn.esprit.speakup.exam.repository.SessionExamenRepository;

// Test unitaire : feedback, la base et RabbitMQ sont remplacés par des mocks
@ExtendWith(MockitoExtension.class)
class NoteServiceTest {

    @Mock SessionExamenRepository sessionRepository;
    @Mock EtapeSessionRepository etapeRepository;
    @Mock AnalyseRecueRepository analyseRecueRepository;
    @Mock FeedbackClient feedbackClient;
    @Mock ExamGradedProducer examGradedProducer;
    @InjectMocks NoteService noteService;

    SessionExamen session;

    @BeforeEach
    void init() {
        session = SessionExamen.builder().id(1L).apprenantId("a1").langue(Langue.FR)
                .niveauVise("B2").statut(StatutSession.EN_ANALYSE).build();
        session.setEtapes(new ArrayList<>());
        session.getEtapes().add(EtapeSession.builder().id(10L).ordre(1).enregistrementId(100L).sessionExamen(session).build());
        session.getEtapes().add(EtapeSession.builder().id(11L).ordre(2).enregistrementId(101L).sessionExamen(session).build());
        lenient().when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));
        lenient().when(sessionRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void toutesValidees_moyenneDesNotesGlobales_etPublication() {
        when(feedbackClient.correctionsParEnregistrement(100L)).thenReturn(List.of(new CorrectionDto(1L, 100L, 12.0, "VALIDEE")));
        when(feedbackClient.correctionsParEnregistrement(101L)).thenReturn(List.of(new CorrectionDto(2L, 101L, 15.0, "VALIDEE")));

        SessionDto dto = noteService.validerNote(1L);

        assertEquals(13.5, dto.noteExamen().noteAjusteeFormateur());
        assertTrue(dto.noteExamen().validee());
        assertEquals(StatutSession.VALIDEE, dto.statut());
        verify(examGradedProducer).publier(session, 13.5);
    }

    @Test
    void revaliderLaMemeNote_nePubliePasDeuxFois() {
        when(feedbackClient.correctionsParEnregistrement(100L)).thenReturn(List.of(new CorrectionDto(1L, 100L, 12.0, "VALIDEE")));
        when(feedbackClient.correctionsParEnregistrement(101L)).thenReturn(List.of(new CorrectionDto(2L, 101L, 15.0, "VALIDEE")));

        noteService.validerNote(1L);
        noteService.validerNote(1L);

        verify(examGradedProducer, times(1)).publier(any(), anyDouble());
    }

    @Test
    void correctionManquante_409() {
        when(feedbackClient.correctionsParEnregistrement(100L)).thenReturn(List.of(new CorrectionDto(1L, 100L, 12.0, "VALIDEE")));
        when(feedbackClient.correctionsParEnregistrement(101L)).thenReturn(List.of());

        assertThrows(ConflictException.class, () -> noteService.validerNote(1L));
        verifyNoInteractions(examGradedProducer);
    }

    @Test
    void correctionBrouillon_409() {
        when(feedbackClient.correctionsParEnregistrement(100L)).thenReturn(List.of(new CorrectionDto(1L, 100L, 12.0, "BROUILLON")));

        assertThrows(ConflictException.class, () -> noteService.validerNote(1L));
    }

    @Test
    void feedbackArrete_503() {
        when(feedbackClient.correctionsParEnregistrement(100L)).thenThrow(mock(RetryableException.class));

        assertThrows(ServiceIndisponibleException.class, () -> noteService.validerNote(1L));
    }

    @Test
    void analyseDeToutesLesEtapes_noteEstimee() {
        when(etapeRepository.findByEnregistrementId(100L)).thenReturn(Optional.of(session.getEtapes().get(0)));
        when(etapeRepository.findByEnregistrementId(101L)).thenReturn(Optional.of(session.getEtapes().get(1)));

        when(analyseRecueRepository.findById(100L)).thenReturn(Optional.of(new AnalyseRecue(100L, "an-1", 50, 50, 50, 50, 50, 50)));
        // étape 2 : prononciation 90, le reste 70 -> moyennes : prononciation 70, autres 60
        when(analyseRecueRepository.findById(101L)).thenReturn(Optional.of(new AnalyseRecue(101L, "an-2", 90, 70, 70, 70, 70, 70)));

        noteService.appliquerAnalyse(100L);
        assertNull(session.getNoteExamen()); // une seule étape analysée : pas encore de note

        noteService.appliquerAnalyse(101L);
        // pondéré sur 100 : 70*0.20 + 60*0.80 = 62 -> 62 / 5 = 12.4 sur 20
        assertEquals(12.4, session.getNoteExamen().getNoteEstimee());
        assertEquals(StatutSession.NOTEE, session.getStatut());
    }

    @Test
    void analyseArriveeAvantLaReponse_estGardee() {
        when(etapeRepository.findByEnregistrementId(100L)).thenReturn(Optional.empty());

        noteService.enregistrerAnalyse("an-1", 100L, 50, 50, 50, 50, 50, 50);
        noteService.appliquerAnalyse(100L); // pas encore d'étape : aucune erreur

        verify(analyseRecueRepository).save(any(AnalyseRecue.class));
        assertNull(session.getNoteExamen());
    }
}
