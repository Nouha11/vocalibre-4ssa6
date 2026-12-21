package tn.esprit.speakup.certificationservice.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.speakup.certificationservice.config.RabbitMQConfig;
import tn.esprit.speakup.certificationservice.enums.Langue;
import tn.esprit.speakup.certificationservice.enums.NiveauCECRL;
import tn.esprit.speakup.certificationservice.services.ICertificationService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Consommateur de l'événement exam.graded (exam-service -> certification-service).
 * Format attendu :
 * {"eventId":"...","sessionId":1,"apprenantId":"...","langue":"FR","niveauVise":"B1","noteFinale":13.5}
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExamGradedListener {

    private final ICertificationService certificationService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitMQConfig.EXAM_GRADED_QUEUE)
    public void recevoir(String message) {
        log.info("exam.graded reçu : {}", message);
        try {
            JsonNode json = objectMapper.readTree(message);
            String eventId = json.hasNonNull("eventId") ? json.path("eventId").asString() : null;
            Long sessionId = json.hasNonNull("sessionId") ? json.path("sessionId").asLong() : null;
            String apprenantId = json.path("apprenantId").asString();
            Langue langue = Langue.valueOf(json.path("langue").asString().toUpperCase());
            NiveauCECRL niveauVise = NiveauCECRL.valueOf(json.path("niveauVise").asString().toUpperCase());
            double noteFinale = json.path("noteFinale").asDouble();

            certificationService.traiterExamGraded(
                    eventId, sessionId, apprenantId, langue, niveauVise, noteFinale);
        } catch (Exception e) {
            // Journaliser sans relancer pour éviter un renvoi en boucle par RabbitMQ
            log.error("exam.graded non traité : {}", e.getMessage(), e);
        }
    }
}
