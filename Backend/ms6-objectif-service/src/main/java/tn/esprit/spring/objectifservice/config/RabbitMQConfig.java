package tn.esprit.spring.objectifservice.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// objectif est CONSOMMATEUR de level.estimated : c'est donc lui qui declare la queue (durable = true)
@Configuration
public class RabbitMQConfig {

    public static final String LEVEL_ESTIMATED_QUEUE = "levelEstimatedQueue";

    @Bean
    public Queue levelEstimatedQueue() {
        return new Queue(LEVEL_ESTIMATED_QUEUE, true);
    }
}
