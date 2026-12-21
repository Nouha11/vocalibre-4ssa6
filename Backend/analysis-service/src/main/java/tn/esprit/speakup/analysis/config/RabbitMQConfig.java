package tn.esprit.speakup.analysis.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// analysis est CONSOMMATEUR de audio.received : c'est donc lui qui declare cette queue (durable = true).
// Les 3 queues de analysis.completed sont declarees par leurs consommateurs (recording, content, exam).
@Configuration
public class RabbitMQConfig {

    public static final String AUDIO_RECEIVED_QUEUE = "audioReceivedQueue";

    @Bean
    public Queue audioReceivedQueue() {
        return new Queue(AUDIO_RECEIVED_QUEUE, true);
    }
}
