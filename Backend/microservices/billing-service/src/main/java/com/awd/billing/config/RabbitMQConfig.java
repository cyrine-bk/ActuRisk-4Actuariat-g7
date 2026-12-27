package com.awd.billing.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Exchange commun a tous les services, et files de billing-service (avec files d'erreurs .dlq). */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "acturisk.events";
    /** Une seule file pour active et resilie : l'ordre des evenements d'un contrat est respecte. */
    public static final String CONTRATS_QUEUE = "billing.contrats";
    public static final String SINISTRE_APPROUVE_QUEUE = "billing.sinistre-approuve";

    @Bean
    public TopicExchange acturiskExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Declarables billingFiles(TopicExchange acturiskExchange) {
        Queue contrats = file(CONTRATS_QUEUE);
        Queue sinistres = file(SINISTRE_APPROUVE_QUEUE);
        return new Declarables(
                contrats, QueueBuilder.durable(CONTRATS_QUEUE + ".dlq").build(),
                sinistres, QueueBuilder.durable(SINISTRE_APPROUVE_QUEUE + ".dlq").build(),
                BindingBuilder.bind(contrats).to(acturiskExchange).with("contrat.active"),
                BindingBuilder.bind(contrats).to(acturiskExchange).with("contrat.resilie"),
                BindingBuilder.bind(sinistres).to(acturiskExchange).with("sinistre.approuve"));
    }

    private static Queue file(String nom) {
        return QueueBuilder.durable(nom).deadLetterExchange("").deadLetterRoutingKey(nom + ".dlq").build();
    }

    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
