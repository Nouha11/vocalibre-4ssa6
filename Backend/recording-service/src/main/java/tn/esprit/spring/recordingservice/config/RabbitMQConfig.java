package tn.esprit.spring.recordingservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    @Value("${vocalibre.rabbitmq.exchange}")
    private String exchangeName;

    @Value("${vocalibre.rabbitmq.queue}")
    private String queueName;

    @Value("${vocalibre.rabbitmq.routing-key}")
    private String routingKey;

    @Bean
    public DirectExchange audioExchange() {
        return new DirectExchange(exchangeName, true, false);
    }

    @Bean
    public Queue audioQueue() {
        return new Queue(queueName, true);
    }

    @Bean
    public Binding audioBinding(
            Queue audioQueue,
            DirectExchange audioExchange) {

        return BindingBuilder
                .bind(audioQueue)
                .to(audioExchange)
                .with(routingKey);
    }

}
