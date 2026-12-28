package fr.acturisk.risque;

import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Remplace RabbitMQ pendant les tests : les messages sont gardés en mémoire. */
@TestConfiguration
class FauxRabbit {
    record Message(String exchange, String cle, Object contenu) {}

    static final List<Message> MESSAGES = new CopyOnWriteArrayList<>();

    @Bean
    RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        return new RabbitTemplate(connectionFactory) {
            @Override
            public void convertAndSend(String exchange, String cle, Object contenu) {
                MESSAGES.add(new Message(exchange, cle, contenu));
            }
        };
    }
}
