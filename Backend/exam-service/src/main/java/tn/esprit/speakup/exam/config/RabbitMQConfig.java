package tn.esprit.speakup.exam.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// exam est CONSOMMATEUR de ces 2 queues : c'est donc lui qui les déclare (durable = true)
// (examGradedQueue n'est pas déclarée ici : c'est certification, son consommateur, qui la déclare)
@Configuration
public class RabbitMQConfig {

    public static final String ANALYSIS_COMPLETED_QUEUE = "analysisCompletedExamQueue";
    public static final String CORRECTION_VALIDEE_QUEUE = "correctionValideeQueue";

    @Bean
    public Queue analysisCompletedExamQueue() {
        return new Queue(ANALYSIS_COMPLETED_QUEUE, true);
    }

    @Bean
    public Queue correctionValideeQueue() {
        return new Queue(CORRECTION_VALIDEE_QUEUE, true);
    }
}
