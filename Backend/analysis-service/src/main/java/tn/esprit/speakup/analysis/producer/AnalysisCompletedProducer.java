package tn.esprit.speakup.analysis.producer;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import tn.esprit.speakup.analysis.model.RapportAnalyse;
import tn.esprit.speakup.analysis.model.ScoreCriteres;
import tools.jackson.databind.ObjectMapper;

/**
 * analysis.completed : analysis -> recording, content, exam.
 * Le meme message dans les 3 queues (chacune declaree par son consommateur, pas ici).
 */
@Service
@RequiredArgsConstructor
public class AnalysisCompletedProducer {

    private static final Logger log = LoggerFactory.getLogger(AnalysisCompletedProducer.class);
    static final List<String> QUEUES = List.of(
            "analysisCompletedRecordingQueue",
            "analysisCompletedContentQueue",
            "analysisCompletedExamQueue");

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public void publier(RapportAnalyse r) {
        ScoreCriteres s = r.getScores();
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("eventId", UUID.randomUUID().toString());
        message.put("analyseId", r.getId());
        message.put("enregistrementId", r.getEnregistrementId());
        message.put("apprenantId", r.getApprenantId());
        message.put("langue", r.getLangue());
        message.put("prononciation", s.getPrononciation());
        message.put("fluidite", s.getFluidite());
        message.put("intonation", s.getIntonation());
        message.put("lexique", s.getLexique());
        message.put("grammaire", s.getGrammaire());
        message.put("coherence", s.getCoherence());
        message.put("niveauEstime", r.getNiveauEstimeCECRL());
        message.put("erreursParType", r.getErreursParType());

        String json = objectMapper.writeValueAsString(message);
        for (String queue : QUEUES) {
            rabbitTemplate.convertAndSend(queue, json);
        }
        log.info("analysis.completed publie dans {} queues : {}", QUEUES.size(), json);
    }
}
