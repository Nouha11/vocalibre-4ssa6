package tn.esprit.speakup.feedback.producer;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class CorrectionProducer {

    private final RabbitTemplate rabbitTemplate;

    public CorrectionProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        try {
            rabbitTemplate.convertAndSend("correctionValideeQueue", message);
            System.out.println("Notification envoyée à RabbitMQ : " + message);
        } catch (AmqpException e) {
            // RabbitMQ arrete : la correction est deja enregistree, on ne renvoie pas d'erreur au formateur
            System.out.println("RabbitMQ indisponible, notification non envoyée : " + e.getMessage());
        }
    }
}
