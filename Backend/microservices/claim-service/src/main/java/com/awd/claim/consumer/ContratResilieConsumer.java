package com.awd.claim.consumer;

import com.awd.claim.config.NotificationProperties;
import com.awd.claim.config.RabbitMQConfig;
import com.awd.claim.event.ContratResilieEvent;
import com.awd.claim.service.ClaimService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

/** Contrat resilie -> signale au gestionnaire les sinistres encore a instruire (aucun n'est modifie). */
@Service
public class ContratResilieConsumer {

    private static final Logger log = LoggerFactory.getLogger(ContratResilieConsumer.class);

    private final ClaimService claimService;
    private final NotificationProperties notification;

    public ContratResilieConsumer(ClaimService claimService, NotificationProperties notification) {
        this.claimService = claimService;
        this.notification = notification;
    }

    @RabbitListener(queues = RabbitMQConfig.CONTRAT_RESILIE_QUEUE)
    public void recevoir(ContratResilieEvent event) {
        log.info("{} contrat {} resilie, {} sinistre(s) encore a instruire", notification.getPrefix(),
                event.numeroContrat(), claimService.compterEnCours(event.idContrat()));
    }
}
