package com.awd.billing;

import com.awd.billing.consumer.ContratConsumer;
import com.awd.billing.consumer.SinistreApprouveConsumer;
import com.awd.billing.dto.CotisationRequest;
import com.awd.billing.dto.CotisationResponse;
import com.awd.billing.dto.PaiementRequest;
import com.awd.billing.entity.MoyenPaiement;
import com.awd.billing.entity.SensPaiement;
import com.awd.billing.entity.StatutCotisation;
import com.awd.billing.event.ContratEvent;
import com.awd.billing.event.CotisationImpayeeEvent;
import com.awd.billing.event.SinistreApprouveEvent;
import com.awd.billing.service.CotisationService;
import com.awd.billing.service.EcheancierService;
import com.awd.billing.service.PaiementService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
class EvenementsTest {

    @MockitoBean
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private ContratConsumer contrats;
    @Autowired
    private SinistreApprouveConsumer sinistres;
    @Autowired
    private CotisationService cotisations;
    @Autowired
    private PaiementService paiements;
    @Autowired
    private EcheancierService echeancier;

    private static ContratEvent contrat(long id, String statut, LocalDate debut, LocalDate fin) {
        return new ContratEvent(id, "CTR-" + id, "e1", statut, new BigDecimal("52.50"), debut, fin);
    }

    @Test
    void echeancierCreeUneSeuleFoisPuisAnnuleSaufLesPayees() {
        LocalDate debut = LocalDate.now().minusDays(25);
        contrats.recevoir(contrat(9001, "ACTIF", debut, null));
        contrats.recevoir(contrat(9001, "ACTIF", debut, null));
        List<CotisationResponse> liste = cotisations.list(9001L, null, null);
        assertEquals(12, liste.size());
        assertTrue(liste.stream().allMatch(c -> c.dateEcheance().isAfter(LocalDate.now())));
        assertTrue(liste.stream().allMatch(c -> c.montant().compareTo(new BigDecimal("52.50")) == 0));

        paiements.payer(liste.get(0).id(), new PaiementRequest(MoyenPaiement.CARTE, false));
        contrats.recevoir(contrat(9001, "RESILIE", debut, null));
        assertEquals(11, cotisations.list(9001L, null, StatutCotisation.ANNULEE).size());
        assertEquals(1, cotisations.list(9001L, null, StatutCotisation.PAYEE).size());
    }

    @Test
    void echeancierLimiteParLaDateDeFin() {
        LocalDate debut = LocalDate.now();
        contrats.recevoir(contrat(9002, "ACTIF", debut, debut.plusMonths(3).minusDays(1)));
        assertEquals(3, cotisations.list(9002L, null, null).size());
    }

    @Test
    void remboursementUnique() {
        SinistreApprouveEvent event = new SinistreApprouveEvent(77L, "SIN-77", "e2", new BigDecimal("360.00"));
        sinistres.recevoir(event);
        sinistres.recevoir(event);
        assertEquals(1, paiements.list("e2", SensPaiement.REMBOURSEMENT).size());
    }

    @Test
    void impayePublieUneSeuleFois() {
        Long id = cotisations.create(new CotisationRequest(9003L, "e3", YearMonth.now(), BigDecimal.TEN,
                LocalDate.now().minusDays(1))).id();
        assertEquals(1, echeancier.detecterImpayes());
        assertEquals(0, echeancier.detecterImpayes());
        assertEquals(StatutCotisation.IMPAYEE, cotisations.get(id).statut());
        verify(rabbitTemplate, times(1)).convertAndSend("acturisk.events", "cotisation.impayee",
                (Object) new CotisationImpayeeEvent(id, 9003L));
        verify(rabbitTemplate, times(1)).convertAndSend(any(String.class), any(String.class), any(Object.class));
    }
}
