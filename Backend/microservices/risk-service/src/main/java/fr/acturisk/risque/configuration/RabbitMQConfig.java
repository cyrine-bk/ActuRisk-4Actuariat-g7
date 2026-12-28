package fr.acturisk.risque.configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ dédiée à risk-service :
 * file durable liée à l'exchange commun acturisk.events sur sinistre.approuve avec DLQ dédiée.
 * Le service publie aussi profil-risque.modifie sur cet exchange (ProfilRisqueProducer).
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "acturisk.events";
    public static final String SINISTRE_APPROUVE_QUEUE = "risk.sinistre-approuve";
    public static final String SINISTRE_APPROUVE_DLQ = SINISTRE_APPROUVE_QUEUE + ".dlq";
    public static final String ROUTING_KEY_SINISTRE_APPROUVE = "sinistre.approuve";

    @Bean
    public TopicExchange acturiskExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue sinistreApprouveQueue() {
        return QueueBuilder.durable(SINISTRE_APPROUVE_QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(SINISTRE_APPROUVE_DLQ)
                .build();
    }

    @Bean
    public Queue sinistreApprouveDlq() {
        return QueueBuilder.durable(SINISTRE_APPROUVE_DLQ).build();
    }

    @Bean
    public Binding sinistreApprouveBinding(Queue sinistreApprouveQueue, TopicExchange acturiskExchange) {
        return BindingBuilder.bind(sinistreApprouveQueue)
                .to(acturiskExchange)
                .with(ROUTING_KEY_SINISTRE_APPROUVE);
    }

    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
