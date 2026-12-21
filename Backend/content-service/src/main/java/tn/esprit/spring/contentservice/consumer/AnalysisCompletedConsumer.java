package tn.esprit.spring.contentservice.consumer;

import java.util.EnumMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import tn.esprit.spring.contentservice.config.RabbitMQConfig;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.entity.enums.TypeErreur;
import tn.esprit.spring.contentservice.service.ProfilErreursService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

// analysis.completed : analysis -> content. Met a jour ProfilErreurs (base des recommandations).
@Service
@RequiredArgsConstructor
public class AnalysisCompletedConsumer {

    private static final Logger log = LoggerFactory.getLogger(AnalysisCompletedConsumer.class);

    private final ProfilErreursService profilErreursService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitMQConfig.ANALYSIS_COMPLETED_QUEUE)
    public void recevoir(String message) {
        log.info("analysis.completed recu : {}", message);
        try {
            JsonNode m = objectMapper.readTree(message);

            // erreursParType : {"GRAMMAIRE": 3, "LEXIQUE": 1}
            Map<TypeErreur, Integer> erreurs = new EnumMap<>(TypeErreur.class);
            for (Map.Entry<String, JsonNode> e : m.path("erreursParType").properties()) {
                try {
                    erreurs.put(TypeErreur.valueOf(e.getKey()), e.getValue().asInt());
                } catch (IllegalArgumentException inconnu) {
                    log.warn("Type d'erreur inconnu ignore : {}", e.getKey());
                }
            }

            profilErreursService.enregistrer(
                    m.path("eventId").asString(),
                    m.path("apprenantId").asString(),
                    Langue.valueOf(m.path("langue").asString()),
                    erreurs);
        } catch (Exception e) {
            // on journalise sans relancer : sinon RabbitMQ renverrait le message en boucle
            log.error("analysis.completed non traite : {}", e.getMessage());
        }
    }
}
