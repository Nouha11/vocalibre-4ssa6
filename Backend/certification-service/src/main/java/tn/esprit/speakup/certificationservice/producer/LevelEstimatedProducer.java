package tn.esprit.speakup.certificationservice.producer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.speakup.certificationservice.entities.NiveauEstime;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Producteur de l'événement level.estimated (certification -> objectif).
 * La queue levelEstimatedQueue est déclarée par objectif-service (consommateur).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LevelEstimatedProducer {

    public static final String QUEUE = "levelEstimatedQueue";

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public void publier(NiveauEstime niveauEstime) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("eventId", UUID.randomUUID().toString());
        message.put("apprenantId", niveauEstime.getApprenantId());
        message.put("langue", niveauEstime.getLangue().name());
        message.put("niveau", niveauEstime.getNiveau().name());

        String json = objectMapper.writeValueAsString(message);
        rabbitTemplate.convertAndSend(QUEUE, json);
        log.info("level.estimated publié : {}", json);
    }
}
