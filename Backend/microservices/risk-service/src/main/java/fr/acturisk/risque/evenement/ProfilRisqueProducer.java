package fr.acturisk.risque.evenement;

import fr.acturisk.risque.configuration.RabbitMQConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publie profil-risque.modifie dans RabbitMQ, seulement apres l'enregistrement en base (AFTER_COMMIT) :
 * une transaction annulee n'envoie donc aucun message.
 * Limite : si RabbitMQ est arrete a cet instant, l'evenement est perdu (erreur dans les logs).
 */
@Service
public class ProfilRisqueProducer {

    private static final Logger log = LoggerFactory.getLogger(ProfilRisqueProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public ProfilRisqueProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void publier(ProfilRisqueModifieEvent event) {
        String routingKey = "profil-risque.modifie";
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, routingKey, event);
            log.info("Evenement publie : {} {}", routingKey, event);
        } catch (AmqpException e) {
            log.error("Evenement NON publie : {} {}", routingKey, event, e);
        }
    }
}
