package tn.esprit.speakup.exam.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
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

import tn.esprit.speakup.exam.client.ContentClient;
import tn.esprit.speakup.exam.dto.ReponseRequest;
import tn.esprit.speakup.exam.dto.SessionResponse;
import tn.esprit.speakup.exam.dto.SessionUpdateRequest;
import tn.esprit.speakup.exam.dto.SujetDto;
import tn.esprit.speakup.exam.exception.ConflictException;
import tn.esprit.speakup.exam.exception.ResourceNotFoundException;
import tn.esprit.speakup.exam.model.EtapeSession;
import tn.esprit.speakup.exam.model.SessionExamen;
import tn.esprit.speakup.exam.model.enums.Certification;
import tn.esprit.speakup.exam.model.enums.Langue;
import tn.esprit.speakup.exam.model.enums.StatutSession;
import tn.esprit.speakup.exam.repository.EtapeSessionRepository;
import tn.esprit.speakup.exam.repository.SessionExamenRepository;

// Règles de passage d'un statut à l'autre et de modification d'une session
@ExtendWith(MockitoExtension.class)
class SessionServiceTest {

    @Mock ContentClient contentClient;
    @Mock SessionExamenRepository repository;
    @Mock EtapeSessionRepository etapeRepository;
    @InjectMocks SessionService sessionService;

    SessionExamen session;
    Certification certification = Certification.values()[0];

    @BeforeEach
    void init() {
        session = SessionExamen.builder().id(1L).apprenantId("a1").sujetId(5L).langue(Langue.FR)
                .certification(certification).niveauVise("B1").statut(StatutSession.CREEE).build();
        session.setEtapes(new ArrayList<>());
        session.getEtapes().add(EtapeSession.builder().id(10L).ordre(1).questionTexte("ancienne").sessionExamen(session).build());
        lenient().when(repository.findById(1L)).thenReturn(Optional.of(session));
        lenient().when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void preparationPuisPassage_dansLOrdre() {
        assertEquals(StatutSession.EN_PREPARATION, sessionService.demarrerPreparation(1L).statut());
        assertNotNull(session.getDebutPreparation());

        assertEquals(StatutSession.EN_PASSAGE, sessionService.demarrerPassage(1L).statut());
        assertNotNull(session.getDebutPassage());
    }

    @Test
    void passageSansPreparation_409() {
        assertThrows(ConflictException.class, () -> sessionService.demarrerPassage(1L));
        assertEquals(StatutSession.CREEE, session.getStatut());
    }

    @Test
    void preparationDejaCommencee_409() {
        sessionService.demarrerPreparation(1L);
        assertThrows(ConflictException.class, () -> sessionService.demarrerPreparation(1L));
    }

    @Test
    void repondreAvantLePassage_409() {
        assertThrows(ConflictException.class,
                () -> sessionService.associerReponse(1L, new ReponseRequest(1, 100L)));
    }

    @Test
    void modifier_changeLeSujetEtRecreeLesEtapes() {
        when(contentClient.sujetAleatoire("EN", "B2", null)).thenReturn(sujet(9L, List.of("q1", "q2")));

        SessionResponse reponse = sessionService.modifier(1L, demande());

        assertEquals(9L, reponse.sujet().id());
        assertEquals(9L, session.getSujetId());
        assertEquals(Langue.EN, session.getLangue());
        assertEquals("B2", session.getNiveauVise());
        assertEquals("a1", session.getApprenantId());
        assertEquals(List.of("q1", "q2"), session.getEtapes().stream().map(EtapeSession::getQuestionTexte).toList());
    }

    @Test
    void modifierUneSessionCommencee_409_sansAppelerContent() {
        session.setStatut(StatutSession.EN_PREPARATION);
        assertThrows(ConflictException.class, () -> sessionService.modifier(1L, demande()));
        verifyNoInteractions(contentClient);
        verify(repository, never()).save(any());
    }

    @Test
    void sessionInconnue_404() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> sessionService.modifier(99L, demande()));
        assertThrows(ResourceNotFoundException.class, () -> sessionService.supprimer(99L));
    }

    private SessionUpdateRequest demande() {
        return new SessionUpdateRequest(Langue.EN, certification, "B2", null);
    }

    private SujetDto sujet(Long id, List<String> relances) {
        return new SujetDto(id, "sujet", "theme", "EN", "B2", null, null, 60, 120, relances, null, null);
    }
}
