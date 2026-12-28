package com.awd.billing.producer;

import com.awd.billing.config.RabbitMQConfig;
import com.awd.billing.event.CotisationImpayeeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publie cotisation.impayee dans RabbitMQ, seulement apres l'enregistrement en base (AFTER_COMMIT) :
 * une transaction annulee n'envoie donc aucun message.
 * Limite : si RabbitMQ est arrete a cet instant, l'evenement est perdu (erreur dans les logs).
 */
@Service
public class CotisationImpayeeProducer {

    private static final Logger log = LoggerFactory.getLogger(CotisationImpayeeProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public CotisationImpayeeProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publier(CotisationImpayeeEvent event) {
        String routingKey = "cotisation.impayee";
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, routingKey, event);
            log.info("Evenement publie : {} {}", routingKey, event);
        } catch (AmqpException e) {
            log.error("Evenement NON publie : {} {}", routingKey, event, e);
        }
    }
}
