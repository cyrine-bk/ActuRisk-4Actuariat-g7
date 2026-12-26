package com.awd.policy.producer;

import com.awd.policy.config.RabbitMQConfig;
import com.awd.policy.entity.StatutContrat;
import com.awd.policy.event.ContratEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publie les evenements du contrat dans RabbitMQ, seulement apres l'enregistrement en base (AFTER_COMMIT) :
 * une transaction annulee n'envoie donc aucun message.
 * Limite : si RabbitMQ est arrete a cet instant, l'evenement est perdu (erreur dans les logs).
 */
@Service
public class ContratProducer {

    private static final Logger log = LoggerFactory.getLogger(ContratProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public ContratProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publier(ContratEvent event) {
        String routingKey = event.statut() == StatutContrat.ACTIF ? "contrat.active" : "contrat.resilie";
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, routingKey, event);
            log.info("Evenement publie : {} {}", routingKey, event);
        } catch (AmqpException e) {
            log.error("Evenement NON publie : {} {}", routingKey, event, e);
        }
    }
}
