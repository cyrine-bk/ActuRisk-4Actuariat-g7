package com.awd.claim.producer;

import com.awd.claim.config.RabbitMQConfig;
import com.awd.claim.model.Claim;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Service;

/**
 * Producteur RabbitMQ (communication asynchrone).
 *
 * @RefreshScope : le prefixe du message vient du Config Server (claim.notification.prefix) ;
 * apres un POST /actuator/refresh (ou /actuator/busrefresh), le nouveau texte est utilise
 * sans redemarrer le service.
 */
@Service
@RefreshScope
public class ClaimProducer {

    private static final Logger log = LoggerFactory.getLogger(ClaimProducer.class);

    private final RabbitTemplate rabbitTemplate;

    @Value("${claim.notification.prefix:Nouveau sinistre declare :}")
    private String prefix;

    public ClaimProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void notifierDeclaration(Claim claim, String declarant) {
        envoyer(prefix + " " + claim.getClaimNumber()
                + " (contrat " + claim.getPolicyId()
                + ", montant " + claim.getClaimedAmount()
                + ") par " + declarant);
    }

    public void notifierChangementStatut(Claim claim) {
        envoyer("Sinistre " + claim.getClaimNumber()
                + " : nouveau statut " + claim.getStatus()
                + " (montant approuve : " + claim.getApprovedAmount() + ")");
    }

    private void envoyer(String message) {
        try {
            // exchange par defaut + routing key = nom de la queue
            rabbitTemplate.convertAndSend(RabbitMQConfig.CLAIM_QUEUE, message);
            log.info("Notification envoyee a RabbitMQ : {}", message);
        } catch (AmqpException e) {
            // RabbitMQ indisponible : la notification est perdue mais le sinistre reste enregistre
            log.warn("RabbitMQ indisponible, notification non envoyee : {}", e.getMessage());
        }
    }
}
