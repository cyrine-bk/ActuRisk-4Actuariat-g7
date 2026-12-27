package com.awd.billing.consumer;

import com.awd.billing.config.RabbitMQConfig;
import com.awd.billing.event.SinistreApprouveEvent;
import com.awd.billing.service.PaiementService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

/** Sinistre approuve -> paiement de sens REMBOURSEMENT. */
@Service
public class SinistreApprouveConsumer {

    private static final Logger log = LoggerFactory.getLogger(SinistreApprouveConsumer.class);

    private final PaiementService paiements;

    public SinistreApprouveConsumer(PaiementService paiements) {
        this.paiements = paiements;
    }

    @RabbitListener(queues = RabbitMQConfig.SINISTRE_APPROUVE_QUEUE)
    public void recevoir(SinistreApprouveEvent event) {
        boolean nouveau = paiements.rembourser(event);
        log.info("Sinistre {} : {}", event.numeroSinistre(),
                nouveau ? "remboursement de " + event.montant() : "deja rembourse, rien a faire");
    }
}
