package com.awd.policy.consumer;

import com.awd.policy.config.RabbitMQConfig;
import com.awd.policy.event.CotisationImpayeeEvent;
import com.awd.policy.service.ContratService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

/** Cotisation impayee -> le contrat actif est suspendu. */
@Service
public class CotisationImpayeeConsumer {

    private static final Logger log = LoggerFactory.getLogger(CotisationImpayeeConsumer.class);

    private final ContratService contratService;

    public CotisationImpayeeConsumer(ContratService contratService) {
        this.contratService = contratService;
    }

    @RabbitListener(queues = RabbitMQConfig.COTISATION_IMPAYEE_QUEUE)
    public void recevoir(CotisationImpayeeEvent event) {
        log.info("Evenement recu : cotisation.impayee {}", event);
        boolean suspendu = contratService.suspendrePourImpaye(event.idContrat());
        log.info("Contrat {} : {}", event.idContrat(), suspendu ? "suspendu" : "non actif, rien a faire");
    }
}
