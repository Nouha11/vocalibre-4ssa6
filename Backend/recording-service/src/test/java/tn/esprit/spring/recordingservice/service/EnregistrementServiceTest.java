package tn.esprit.spring.recordingservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.spring.recordingservice.client.ContentClient;
import tn.esprit.spring.recordingservice.client.SujetDTO;
import tn.esprit.spring.recordingservice.consumer.AnalysisCompletedConsumer;
import tn.esprit.spring.recordingservice.entity.Enregistrement;
import tn.esprit.spring.recordingservice.entity.EvenementOutbox;
import tn.esprit.spring.recordingservice.entity.enums.StatutEnregistrement;
import tn.esprit.spring.recordingservice.repository.ConsentementAudioRepository;
import tn.esprit.spring.recordingservice.repository.EnregistrementRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnregistrementServiceTest {

    @Mock EnregistrementRepository repository;
    @Mock ContentClient contentClient;
    @Mock EvenementOutboxService outboxService;
    @Mock StockageAudioService stockageAudio;

    private final ObjectMapper mapper = new ObjectMapper();

    private EnregistrementService service() {
        return new EnregistrementService(repository, mock(ConsentementAudioRepository.class), contentClient, outboxService, mapper, stockageAudio);
    }

    private Enregistrement enregistrement() {
        return Enregistrement.builder().id(5L).utilisateurId(7L).sujetId(1L)
                .nomFichier("a.wav").cheminStockage("/audio/a.wav").dureeSecondes(90)
                .statut(StatutEnregistrement.UPLOADED).build();
    }

    // audio.received contient exactement les champs attendus par analysis-service
    @Test
    void evenementAudioReceivedComplet() throws Exception {
        SujetDTO sujet = new SujetDTO();
        sujet.setLangue("FR");
        sujet.setNiveau("B1");
        when(contentClient.obtenirSujet(1L)).thenReturn(sujet);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        service().ajouter(enregistrement());

        ArgumentCaptor<EvenementOutbox> evenement = ArgumentCaptor.forClass(EvenementOutbox.class);
        verify(outboxService).ajouter(evenement.capture());
        JsonNode m = mapper.readTree(evenement.getValue().getPayload());
        assertEquals(8, m.size());
        assertFalse(m.path("eventId").asText().isBlank());
        assertEquals(5, m.path("enregistrementId").asLong());
        assertEquals("7", m.path("apprenantId").asText());
        assertEquals(1, m.path("sujetId").asLong());
        assertEquals("FR", m.path("langue").asText());
        assertEquals("B1", m.path("niveau").asText());
        assertEquals("/audio/a.wav", m.path("cheminStockage").asText());
        assertEquals(90, m.path("dureeSecondes").asInt());
    }

    @Test
    void champObligatoireManquant400() {
        Enregistrement e = enregistrement();
        e.setSujetId(null);
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> service().ajouter(e)).getStatusCode().value());
        verifyNoInteractions(contentClient, repository);
    }

    // analysis.completed : UPLOADED -> ANALYZED ; un message invalide est ignore
    @Test
    void analysisCompletedPasseAAnalyzed() {
        Enregistrement e = enregistrement();
        when(repository.findById(5L)).thenReturn(Optional.of(e));
        AnalysisCompletedConsumer consumer = new AnalysisCompletedConsumer(service(), mapper);

        consumer.recevoir("{\"eventId\":\"x\",\"enregistrementId\":5}");
        assertEquals(StatutEnregistrement.ANALYZED, e.getStatut());

        assertDoesNotThrow(() -> consumer.recevoir("pas du json"));
    }
}
