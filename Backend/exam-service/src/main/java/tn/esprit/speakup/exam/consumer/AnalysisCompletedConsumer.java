package tn.esprit.speakup.exam.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import tn.esprit.speakup.exam.config.RabbitMQConfig;
import tn.esprit.speakup.exam.service.NoteService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

// analysis.completed : analysis -> exam. Enregistre les scores IA de l'étape correspondante.
@Service
@RequiredArgsConstructor
public class AnalysisCompletedConsumer {

    private static final Logger log = LoggerFactory.getLogger(AnalysisCompletedConsumer.class);

    private final NoteService noteService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitMQConfig.ANALYSIS_COMPLETED_QUEUE)
    public void recevoir(String message) {
        log.info("analysis.completed reçu : {}", message);
        try {
            JsonNode m = objectMapper.readTree(message);
            long enregistrementId = m.path("enregistrementId").asLong();
            noteService.enregistrerAnalyse(
                    m.path("analyseId").asString(),
                    enregistrementId,
                    m.path("prononciation").asDouble(),
                    m.path("fluidite").asDouble(),
                    m.path("intonation").asDouble(),
                    m.path("lexique").asDouble(),
                    m.path("grammaire").asDouble(),
                    m.path("coherence").asDouble());
            noteService.appliquerAnalyse(enregistrementId);
        } catch (Exception e) {
            // on journalise sans relancer : sinon RabbitMQ renverrait le message en boucle
            log.error("analysis.completed non traité : {}", e.getMessage());
        }
    }
}
