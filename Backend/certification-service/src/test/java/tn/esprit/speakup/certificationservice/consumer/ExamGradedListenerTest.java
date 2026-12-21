package tn.esprit.speakup.certificationservice.consumer;

import org.junit.jupiter.api.Test;
import tn.esprit.speakup.certificationservice.enums.Langue;
import tn.esprit.speakup.certificationservice.enums.NiveauCECRL;
import tn.esprit.speakup.certificationservice.services.ICertificationService;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ExamGradedListenerTest {

    @Test
    void recevoir_parseMessageEtAppelleTraitement() {
        ICertificationService service = mock(ICertificationService.class);
        ExamGradedListener listener = new ExamGradedListener(service, new ObjectMapper());

        String payload = """
                {"eventId":"2394e8c6-1234-4567-8901-abcdef123456","sessionId":1,"apprenantId":"sarra","langue":"FR","niveauVise":"B1","noteFinale":13.5}
                """;

        listener.recevoir(payload);

        verify(service).traiterExamGraded(
                "2394e8c6-1234-4567-8901-abcdef123456",
                1L,
                "sarra",
                Langue.FR,
                NiveauCECRL.B1,
                13.5
        );
    }

    @Test
    void recevoir_jsonInvalide_neRelancePasException() {
        ICertificationService service = mock(ICertificationService.class);
        ExamGradedListener listener = new ExamGradedListener(service, new ObjectMapper());

        listener.recevoir("not-json");

        verifyNoInteractions(service);
    }
}
