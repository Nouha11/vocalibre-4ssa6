package tn.esprit.speakup.feedback.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class CorrectionProducer {

    private final RabbitTemplate rabbitTemplate;

    public CorrectionProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        rabbitTemplate.convertAndSend("correctionValideeQueue", message);
        System.out.println("Notification envoyée à RabbitMQ : " + message);
    }
}
