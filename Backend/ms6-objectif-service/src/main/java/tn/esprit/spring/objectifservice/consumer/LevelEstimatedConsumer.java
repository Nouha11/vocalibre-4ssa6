package tn.esprit.spring.objectifservice.consumer;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.spring.objectifservice.config.RabbitMQConfig;
import tn.esprit.spring.objectifservice.entity.enums.Langue;
import tn.esprit.spring.objectifservice.entity.enums.NiveauCECRL;
import tn.esprit.spring.objectifservice.service.ObjectifService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

// level.estimated : certification -> objectif. Le niveau estime d'un apprenant a change.
@Service
@RequiredArgsConstructor
public class LevelEstimatedConsumer {

    private static final Logger log = LoggerFactory.getLogger(LevelEstimatedConsumer.class);

    private final ObjectifService objectifService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitMQConfig.LEVEL_ESTIMATED_QUEUE)
    public void recevoir(String message) {
        log.info("level.estimated recu : {}", message);
        try {
            JsonNode m = objectMapper.readTree(message);
            int atteints = objectifService.marquerAtteints(
                    m.path("apprenantId").asString(),
                    Langue.valueOf(m.path("langue").asString()),
                    NiveauCECRL.valueOf(m.path("niveau").asString()));
            log.info("{} objectif(s) passe(s) a ATTEINT", atteints);
        } catch (Exception e) {
            // on journalise sans relancer : sinon RabbitMQ renverrait le message en boucle
            log.error("level.estimated non traite : {}", e.getMessage());
        }
    }
}
