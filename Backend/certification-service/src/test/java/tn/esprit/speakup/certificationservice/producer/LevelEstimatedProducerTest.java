package tn.esprit.speakup.certificationservice.producer;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tn.esprit.speakup.certificationservice.entities.NiveauEstime;
import tn.esprit.speakup.certificationservice.enums.Langue;
import tn.esprit.speakup.certificationservice.enums.NiveauCECRL;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class LevelEstimatedProducerTest {

    @Test
    void publier_envoieJsonConformeSurLevelEstimatedQueue() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        ObjectMapper objectMapper = new ObjectMapper();
        LevelEstimatedProducer producer = new LevelEstimatedProducer(rabbitTemplate, objectMapper);

        NiveauEstime ne = NiveauEstime.builder()
                .apprenantId("sarra")
                .langue(Langue.FR)
                .niveau(NiveauCECRL.B1)
                .build();

        producer.publier(ne);

        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(rabbitTemplate).convertAndSend(eq("levelEstimatedQueue"), payloadCaptor.capture());

        JsonNode json = objectMapper.readTree(payloadCaptor.getValue());
        assertThat(json.path("eventId").asString()).isNotBlank();
        assertThat(json.path("apprenantId").asString()).isEqualTo("sarra");
        assertThat(json.path("langue").asString()).isEqualTo("FR");
        assertThat(json.path("niveau").asString()).isEqualTo("B1");
    }
}
