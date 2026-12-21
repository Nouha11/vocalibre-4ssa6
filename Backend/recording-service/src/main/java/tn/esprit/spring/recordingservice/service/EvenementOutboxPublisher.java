
package tn.esprit.spring.recordingservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import tn.esprit.spring.recordingservice.entity.EvenementOutbox;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class EvenementOutboxPublisher {

    private final EvenementOutboxService evenementOutboxService;
    private final RabbitTemplate rabbitTemplate;

    @Value("${vocalibre.rabbitmq.exchange}")
    private String exchange;

    @Value("${vocalibre.rabbitmq.routing-key}")
    private String routingKey;

    // Vérifier les événements en attente toutes les 5 secondes
    @Scheduled(fixedDelay = 5000)
    public void publierEvenementsEnAttente() {

        List<EvenementOutbox> evenements =
                evenementOutboxService.recupererEvenementsEnAttente();

        for (EvenementOutbox evenement : evenements) {
            publierEvenement(evenement);
        }
    }

    private void publierEvenement(EvenementOutbox evenement) {

        try {
            CorrelationData correlationData =
                    new CorrelationData("outbox-" + evenement.getId());

            rabbitTemplate.convertAndSend(
                    exchange,
                    routingKey,
                    evenement.getPayload(),
                    correlationData
            );

            // Attendre la confirmation du Broker
            CorrelationData.Confirm confirm =
                    correlationData.getFuture().get(10, TimeUnit.SECONDS);

            if (confirm.isAck()) {

                // Vérifier qu'aucun retour n'indique un message non routable
                if (correlationData.getReturned() == null) {
                    evenementOutboxService.marquerCommePublie(
                            evenement.getId()
                    );

                    log.info(
                            "Événement Outbox {} publié avec succès",
                            evenement.getId()
                    );
                } else {
                    log.error(
                            "Événement {} non routable : {}",
                            evenement.getId(),
                            correlationData.getReturned()
                    );
                }

            } else {
                log.error(
                        "RabbitMQ a refusé l'événement {} : {}",
                        evenement.getId(),
                        confirm.getReason()
                );
            }

        } catch (Exception e) {
            log.error(
                    "Erreur de publication de l'événement Outbox {}",
                    evenement.getId(),
                    e
            );
        }
    }
}
