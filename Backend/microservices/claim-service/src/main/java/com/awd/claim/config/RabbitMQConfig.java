package com.awd.claim.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exchange commun a tous les services, et file de claim-service.
 * Le consommateur declare sa file : policy-service publie contrat.resilie sans connaitre cette file.
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "acturisk.events";
    public static final String CONTRAT_RESILIE_QUEUE = "claim.contrat-resilie";
    public static final String CONTRAT_RESILIE_QUEUE_DLQ = CONTRAT_RESILIE_QUEUE + ".dlq";

    @Bean
    public TopicExchange acturiskExchange() {
        return new TopicExchange(EXCHANGE);
    }

    /** Apres 3 echecs, le message part dans la file .dlq au lieu de tourner en boucle. */
    @Bean
    public Queue contratResilieQueue() {
        return QueueBuilder.durable(CONTRAT_RESILIE_QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(CONTRAT_RESILIE_QUEUE_DLQ)
                .build();
    }

    @Bean
    public Queue contratResilieDlq() {
        return QueueBuilder.durable(CONTRAT_RESILIE_QUEUE_DLQ).build();
    }

    @Bean
    public Binding contratResilieBinding(Queue contratResilieQueue, TopicExchange acturiskExchange) {
        return BindingBuilder.bind(contratResilieQueue).to(acturiskExchange).with("contrat.resilie");
    }

    /** Messages en JSON : lisibles aussi par le service Python. */
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
