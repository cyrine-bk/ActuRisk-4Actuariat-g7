package com.awd.claim.consumer;

import com.awd.claim.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

/**
 * Consommateur RabbitMQ : ecoute les evenements publies par policy-service
 * (ex : "Contrat 5 resilie") dans la queue policyQueue et affiche une notification.
 */
@Service
public class ClaimConsumer {

    @RabbitListener(queues = RabbitMQConfig.POLICY_QUEUE)
    public void recevoirEvenementContrat(String message) {
        System.out.println("===========================");
        System.out.println("  NOUVELLE NOTIFICATION    ");
        System.out.println("  (claim-service)          ");
        System.out.println("===========================");
        System.out.println(message);
        System.out.println("===========================");
    }
}
