package fr.acturisk.risque.consommateur;

import fr.acturisk.risque.configuration.RabbitMQConfig;
import fr.acturisk.risque.evenement.SinistreApprouveEvent;
import fr.acturisk.risque.service.SinistreRisqueService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Consomme les événements sinistre.approuve publiés par claim-service pour mettre à jour
 * l'historique de sinistres du profil de risque de manière idempotente.
 */
@Service
public class SinistreApprouveConsumer {

    private static final Logger log = LoggerFactory.getLogger(SinistreApprouveConsumer.class);

    private final SinistreRisqueService service;

    public SinistreApprouveConsumer(SinistreRisqueService service) {
        this.service = service;
    }

    @RabbitListener(queues = RabbitMQConfig.SINISTRE_APPROUVE_QUEUE)
    public void recevoir(SinistreApprouveEvent event) {
        try {
            boolean traite = service.traiterSinistreApprouve(event);
            if (traite) {
                log.info("Sinistre approuvé {} (id={}) pris en compte pour l’assuré {}",
                        event.numeroSinistre(), event.idSinistre(), event.idAssure());
            } else {
                log.info("Doublon ignoré pour le sinistre approuvé {} (id={})",
                        event.numeroSinistre(), event.idSinistre());
            }
        } catch (DataIntegrityViolationException ex) {
            if (event != null && service.estDejaTraite(event.idSinistre())) {
                log.info("Doublon concurrent ignoré pour le sinistre approuvé {} (id={})",
                        event.numeroSinistre(), event.idSinistre());
                return;
            }
            throw ex;
        }
    }
}
