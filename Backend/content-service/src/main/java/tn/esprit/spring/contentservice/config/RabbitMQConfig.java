package tn.esprit.spring.contentservice.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// content est CONSOMMATEUR de analysis.completed : c'est donc lui qui declare sa queue (durable = true)
@Configuration
public class RabbitMQConfig {

    public static final String ANALYSIS_COMPLETED_QUEUE = "analysisCompletedContentQueue";

    @Bean
    public Queue analysisCompletedContentQueue() {
        return new Queue(ANALYSIS_COMPLETED_QUEUE, true);
    }
}
