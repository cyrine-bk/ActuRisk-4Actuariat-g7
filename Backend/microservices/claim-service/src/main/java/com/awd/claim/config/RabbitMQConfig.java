package com.awd.claim.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Files RabbitMQ du claim-service (atelier RabbitMQ : messages texte, exchange par defaut).
 *
 * - claimQueue  : le claim-service PUBLIE ici ses evenements (sinistre declare, statut modifie).
 *                 Les autres services (billing, risk...) pourront les consommer.
 * - policyQueue : le claim-service CONSOMME ici les evenements publies par policy-service.
 */
@Configuration
public class RabbitMQConfig {

    public static final String CLAIM_QUEUE = "claimQueue";
    public static final String POLICY_QUEUE = "policyQueue";

    /** Queue durable : sa definition survit au redemarrage du broker. */
    @Bean
    public Queue claimQueue() {
        return new Queue(CLAIM_QUEUE, true);
    }

    @Bean
    public Queue policyQueue() {
        return new Queue(POLICY_QUEUE, true);
    }
}
