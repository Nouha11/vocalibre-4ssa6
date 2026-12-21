package tn.esprit.speakup.certificationservice.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ de certification-service.
 * Déclare uniquement les queues consommées par ce service (examGradedQueue).
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXAM_GRADED_QUEUE = "examGradedQueue";

    @Bean
    public Queue examGradedQueue() {
        return new Queue(EXAM_GRADED_QUEUE, true);
    }
}
