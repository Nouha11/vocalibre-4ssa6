package tn.esprit.speakup.analysis.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import tn.esprit.speakup.analysis.config.RabbitMQConfig;
import tn.esprit.speakup.analysis.service.AnalyseService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

// audio.received : recording -> analysis. Un enregistrement vient d'etre depose : lancer l'analyse.
// Les infos du sujet (langue, niveau) arrivent dans l'evenement : analysis n'appelle plus content.
@Service
@RequiredArgsConstructor
public class AudioReceivedConsumer {

    private static final Logger log = LoggerFactory.getLogger(AudioReceivedConsumer.class);

    private final AnalyseService analyseService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitMQConfig.AUDIO_RECEIVED_QUEUE)
    public void recevoir(String message) {
        log.info("audio.received recu : {}", message);
        try {
            JsonNode m = objectMapper.readTree(message);
            if (!m.hasNonNull("enregistrementId")) {
                log.error("audio.received sans enregistrementId : ignore");
                return;
            }
            analyseService.analyser(
                    m.path("enregistrementId").asLong(),
                    m.path("apprenantId").asString(),
                    m.path("sujetId").asLong(),
                    m.path("langue").asString(),
                    m.path("niveau").asString(),
                    m.path("cheminStockage").asString(),
                    m.path("dureeSecondes").asInt());
        } catch (Exception e) {
            // on journalise sans relancer : sinon RabbitMQ renverrait le message en boucle
            log.error("audio.received non traite : {}", e.getMessage());
        }
    }
}
