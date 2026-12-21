package tn.esprit.speakup.exam.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import tn.esprit.speakup.exam.config.RabbitMQConfig;
import tn.esprit.speakup.exam.exception.ConflictException;
import tn.esprit.speakup.exam.repository.EtapeSessionRepository;
import tn.esprit.speakup.exam.service.NoteService;
import tools.jackson.databind.ObjectMapper;

// correction.validee : feedback -> exam. Une correction vient d'être validée :
// on retente la validation de la note de la session (appel synchrone exam -> feedback).
@Service
@RequiredArgsConstructor
public class CorrectionValideeConsumer {

    private static final Logger log = LoggerFactory.getLogger(CorrectionValideeConsumer.class);

    private final EtapeSessionRepository etapeRepository;
    private final NoteService noteService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitMQConfig.CORRECTION_VALIDEE_QUEUE)
    public void recevoir(String message) {
        log.info("correction.validee reçu : {}", message);
        try {
            Long enregistrementId = objectMapper.readTree(message).path("enregistrementId").asLong();
            etapeRepository.findByEnregistrementId(enregistrementId).ifPresentOrElse(
                    etape -> noteService.validerNote(etape.getSessionExamen().getId()),
                    () -> log.info("Enregistrement {} hors épreuve : ignoré", enregistrementId));
        } catch (ConflictException e) {
            // normal : les autres étapes ne sont pas encore toutes corrigées
            log.info("Note pas encore validable : {}", e.getMessage());
        } catch (Exception e) {
            // ex. feedback arrêté : le formateur pourra relancer avec PUT /api/sessions/{id}/note
            log.error("correction.validee non traité : {}", e.getMessage());
        }
    }
}
