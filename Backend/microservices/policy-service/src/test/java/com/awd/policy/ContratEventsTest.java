package com.awd.policy;

import com.awd.policy.client.ScoringClient;
import com.awd.policy.consumer.CotisationImpayeeConsumer;
import com.awd.policy.dto.*;
import com.awd.policy.entity.StatutContrat;
import com.awd.policy.entity.TypeSoin;
import com.awd.policy.event.ContratEvent;
import com.awd.policy.event.CotisationImpayeeEvent;
import com.awd.policy.exception.ConflictException;
import com.awd.policy.exception.ResourceNotFoundException;
import com.awd.policy.service.ContratService;
import com.awd.policy.service.FormuleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class ContratEventsTest {

    @MockitoBean
    private RabbitTemplate rabbitTemplate;
    @MockitoBean
    private ScoringClient scoringClient;
    @Autowired
    private ContratService contrats;
    @Autowired
    private FormuleService formules;
    @Autowired
    private CotisationImpayeeConsumer consumer;
    @Autowired
    private TransactionTemplate transaction;

    private Long id;

    @BeforeEach
    void creerContrat() {
        when(scoringClient.calculerDevis(any())).thenReturn(new DevisResponse(new BigDecimal("52.5"), 0.17));
        Long formule = formules.create(new FormuleRequest("F-" + UUID.randomUUID(), new BigDecimal("45.00"), null,
                List.of(new GarantieRequest(TypeSoin.DENTAIRE, 80.0, new BigDecimal("500"))))).id();
        id = contrats.create(new ContratRequest("a1", formule, LocalDate.now(), null)).id();
    }

    private void verifierPublication(String cle, StatutContrat ancien) {
        verify(rabbitTemplate).convertAndSend(eq("acturisk.events"), eq(cle),
                (Object) argThat(e -> e instanceof ContratEvent c && c.idContrat().equals(id)
                        && c.ancienStatut() == ancien && c.idAssure().equals("a1")));
    }

    @Test
    void activationEtResiliationPubliees() {
        contrats.changerStatut(id, StatutContrat.ACTIF);
        verifierPublication("contrat.active", StatutContrat.BROUILLON);
        contrats.changerStatut(id, StatutContrat.RESILIE);
        verifierPublication("contrat.resilie", StatutContrat.ACTIF);
    }

    @Test
    void creationSuspensionEtTransitionRefuseeNePublientRien() {
        assertThrows(ConflictException.class, () -> contrats.changerStatut(id, StatutContrat.SUSPENDU));
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void transactionAnnuleeNePublieRien() {
        transaction.executeWithoutResult(tx -> {
            contrats.changerStatut(id, StatutContrat.ACTIF);
            tx.setRollbackOnly();
        });
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void rabbitArreteNeBloquePasLeContrat() {
        doThrow(new AmqpConnectException(new java.net.ConnectException()))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        contrats.changerStatut(id, StatutContrat.ACTIF);
        assertEquals(StatutContrat.ACTIF, contrats.findById(id).statut());
    }

    @Test
    void impayeSuspendUneSeuleFois() {
        contrats.changerStatut(id, StatutContrat.ACTIF);
        consumer.recevoir(new CotisationImpayeeEvent(5L, id));
        assertEquals(StatutContrat.SUSPENDU, contrats.findById(id).statut());
        consumer.recevoir(new CotisationImpayeeEvent(5L, id));
        assertEquals(StatutContrat.SUSPENDU, contrats.findById(id).statut());
    }

    @Test
    void impayeSurContratInconnuEstUneErreur() {
        assertThrows(ResourceNotFoundException.class,
                () -> consumer.recevoir(new CotisationImpayeeEvent(5L, 999999L)));
    }

    @Test
    void primeAjusteeParLeScoring() {
        ContratResponse contrat = contrats.findById(id);
        assertEquals(new BigDecimal("52.50"), contrat.primeMensuelle());
        assertEquals(0.17, contrat.scoreRisque());
        verify(scoringClient).calculerDevis(argThat(d -> d.idAssure().equals("a1")
                && d.primeDeBase().compareTo(new BigDecimal("45")) == 0));
    }
}
