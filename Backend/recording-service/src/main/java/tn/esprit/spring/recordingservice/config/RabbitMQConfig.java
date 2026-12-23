package tn.esprit.spring.recordingservice.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// recording est CONSOMMATEUR de analysis.completed : c'est donc lui qui declare sa queue (durable = true)
// (audioReceivedQueue n'est pas declaree ici : c'est analysis, son consommateur, qui la declare)
@Configuration
public class RabbitMQConfig {

    public static final String ANALYSIS_COMPLETED_QUEUE = "analysisCompletedRecordingQueue";

    @Bean
    public Queue analysisCompletedRecordingQueue() {
        return new Queue(ANALYSIS_COMPLETED_QUEUE, true);
    }
}
