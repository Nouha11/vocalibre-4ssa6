package tn.esprit.spring.recordingservice.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import tn.esprit.spring.recordingservice.config.RabbitMQConfig;
import tn.esprit.spring.recordingservice.service.EnregistrementService;

// analysis.completed : analysis -> recording. L'enregistrement passe a ANALYZED,
// le formateur peut alors le corriger dans feedback-service.
@Service
@RequiredArgsConstructor
@Slf4j
public class AnalysisCompletedConsumer {

    private final EnregistrementService enregistrementService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitMQConfig.ANALYSIS_COMPLETED_QUEUE)
    public void recevoir(String message) {
        log.info("analysis.completed recu : {}", message);
        try {
            JsonNode m = objectMapper.readTree(message);
            enregistrementService.marquerAnalyse(m.path("enregistrementId").asLong());
        } catch (Exception e) {
            // on journalise sans relancer : sinon RabbitMQ renverrait le message en boucle
            log.error("analysis.completed non traite : {}", e.getMessage());
        }
    }
}
