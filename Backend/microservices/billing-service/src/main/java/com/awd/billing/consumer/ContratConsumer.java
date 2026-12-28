package com.awd.billing.consumer;

import com.awd.billing.config.RabbitMQConfig;
import com.awd.billing.event.ContratEvent;
import com.awd.billing.service.EcheancierService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

/** Contrat active -> echeancier cree. Contrat resilie -> cotisations en attente annulees. */
@Service
public class ContratConsumer {

    private static final Logger log = LoggerFactory.getLogger(ContratConsumer.class);

    private final EcheancierService echeancier;

    public ContratConsumer(EcheancierService echeancier) {
        this.echeancier = echeancier;
    }

    @RabbitListener(queues = RabbitMQConfig.CONTRATS_QUEUE)
    public void recevoir(ContratEvent event) {
        if ("ACTIF".equals(event.statut())) {
            log.info("Contrat {} active : {} cotisation(s) creee(s)", event.idContrat(), echeancier.creer(event));
        } else if ("RESILIE".equals(event.statut())) {
            log.info("Contrat {} resilie : {} cotisation(s) annulee(s)", event.idContrat(),
                    echeancier.annuler(event.idContrat()));
        } else {
            throw new IllegalArgumentException("Statut inattendu : " + event);
        }
    }
}
