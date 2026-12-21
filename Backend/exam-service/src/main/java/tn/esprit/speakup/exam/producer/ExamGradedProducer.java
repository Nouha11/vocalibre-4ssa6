package tn.esprit.speakup.exam.producer;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import tn.esprit.speakup.exam.model.SessionExamen;
import tools.jackson.databind.ObjectMapper;

// exam.graded : exam -> certification (queue déclarée par certification)
@Service
@RequiredArgsConstructor
public class ExamGradedProducer {

    private static final Logger log = LoggerFactory.getLogger(ExamGradedProducer.class);
    private static final String QUEUE = "examGradedQueue";

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public void publier(SessionExamen session, double noteFinale) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("eventId", UUID.randomUUID().toString());
        message.put("sessionId", session.getId());
        message.put("apprenantId", session.getApprenantId());
        message.put("langue", session.getLangue().name());
        message.put("niveauVise", session.getNiveauVise());
        message.put("noteFinale", noteFinale);

        String json = objectMapper.writeValueAsString(message);
        rabbitTemplate.convertAndSend(QUEUE, json);
        log.info("exam.graded publié : {}", json);
    }
}
