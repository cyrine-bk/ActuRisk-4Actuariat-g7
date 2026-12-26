package com.awd.policy.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exchange commun a tous les services, et file de policy-service.
 * Le consommateur declare sa file : billing-service publie cotisation.impayee sans connaitre cette file.
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "acturisk.events";
    public static final String COTISATION_IMPAYEE_QUEUE = "policy.cotisation-impayee";
    public static final String COTISATION_IMPAYEE_QUEUE_DLQ = COTISATION_IMPAYEE_QUEUE + ".dlq";

    @Bean
    public TopicExchange acturiskExchange() {
        return new TopicExchange(EXCHANGE);
    }

    /** Apres 3 echecs, le message part dans la file .dlq au lieu de tourner en boucle. */
    @Bean
    public Queue cotisationImpayeeQueue() {
        return QueueBuilder.durable(COTISATION_IMPAYEE_QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(COTISATION_IMPAYEE_QUEUE_DLQ)
                .build();
    }

    @Bean
    public Queue cotisationImpayeeDlq() {
        return QueueBuilder.durable(COTISATION_IMPAYEE_QUEUE_DLQ).build();
    }

    @Bean
    public Binding cotisationImpayeeBinding(Queue cotisationImpayeeQueue, TopicExchange acturiskExchange) {
        return BindingBuilder.bind(cotisationImpayeeQueue).to(acturiskExchange).with("cotisation.impayee");
    }

    /** Messages en JSON : lisibles aussi par le service Python. */
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
