package com.awd.claim.service;

import com.awd.claim.client.PolicyClient;
import com.awd.claim.dto.ClaimRequest;
import com.awd.claim.dto.ContratDto;
import com.awd.claim.dto.GarantieDto;
import com.awd.claim.event.SinistreApprouveEvent;
import com.awd.claim.exception.ClaimNotFoundException;
import com.awd.claim.exception.ConflictException;
import com.awd.claim.model.Claim;
import com.awd.claim.model.ClaimStatus;
import com.awd.claim.repository.ClaimRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional
public class ClaimService {

    private final ClaimRepository repository;
    private final PolicyClient policyClient;
    private final ApplicationEventPublisher events;

    public ClaimService(ClaimRepository repository, PolicyClient policyClient, ApplicationEventPublisher events) {
        this.repository = repository;
        this.policyClient = policyClient;
        this.events = events;
    }

    /**
     * Un sinistre n'est accepte que sur un contrat existant et ACTIF (appel OpenFeign).
     * Le jeton est transmis : policy-service refuse (403) le contrat d'un autre assure.
     */
    public Claim create(ClaimRequest request) {
        ContratDto contrat = verifierContratActif(request.policyId());
        Claim claim = new Claim();
        claim.setIdAssure(contrat.idAssure());
        claim.setClaimNumber("SIN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        claim.setDeclarationDate(LocalDate.now());
        claim.setStatus(ClaimStatus.DECLARED);
        apply(claim, request);
        return repository.save(claim);
    }

    @Transactional(readOnly = true)
    public List<Claim> findAll(ClaimStatus status, String idAssure) {
        if (idAssure != null) {
            return status == null ? repository.findByIdAssure(idAssure)
                    : repository.findByIdAssureAndStatus(idAssure, status);
        }
        return status == null ? repository.findAll() : repository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public Claim findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new ClaimNotFoundException(id));
    }

    public Claim update(Long id, ClaimRequest request) {
        Claim claim = findById(id);
        if (!claim.getPolicyId().equals(request.policyId())) {
            claim.setIdAssure(verifierContratActif(request.policyId()).idAssure());
        }
        apply(claim, request);
        return repository.save(claim);
    }

    public Claim updateStatus(Long id, ClaimStatus status, BigDecimal approvedAmount) {
        Claim claim = findById(id);
        ClaimStatus ancien = claim.getStatus();
        claim.setStatus(status);
        if (status == ClaimStatus.APPROVED || status == ClaimStatus.PAID) {
            if (approvedAmount != null) {
                claim.setApprovedAmount(approvedAmount);
            } else if (status == ClaimStatus.APPROVED || claim.getApprovedAmount() == null) {
                // Par defaut : montant calcule avec la garantie du contrat.
                // Au paiement, un montant deja approuve est conserve.
                claim.setApprovedAmount(calculerRemboursement(claim));
            }
        } else if (status == ClaimStatus.REJECTED) {
            claim.setApprovedAmount(BigDecimal.ZERO);
        }
        // Une seule publication par approbation : evite un double remboursement
        if (status == ClaimStatus.APPROVED && ancien != ClaimStatus.APPROVED && ancien != ClaimStatus.PAID) {
            events.publishEvent(SinistreApprouveEvent.of(claim)); // envoye a RabbitMQ par SinistreProducer
        }
        return repository.save(claim);
    }

    /** Sinistres du contrat ni approuves, ni rejetes, ni payes. */
    @Transactional(readOnly = true)
    public long compterEnCours(Long policyId) {
        return repository.countByPolicyIdAndStatusIn(policyId,
                List.of(ClaimStatus.DECLARED, ClaimStatus.UNDER_REVIEW));
    }

    public void delete(Long id) {
        repository.delete(findById(id));
    }

    private ContratDto verifierContratActif(Long policyId) {
        ContratDto contrat = policyClient.findContratById(policyId);
        if (!contrat.estActif()) {
            throw new ConflictException("Le contrat " + policyId + " n'est pas actif (statut "
                    + contrat.statut() + ")");
        }
        return contrat;
    }

    /** Montant reclame x taux de couverture, limite a ce qui reste du plafond annuel. */
    private BigDecimal calculerRemboursement(Claim claim) {
        if (claim.getTypeSoin() == null) {
            throw new ConflictException("Type de soin non renseigne : precisez approvedAmount");
        }
        ContratDto contrat = policyClient.findContratById(claim.getPolicyId());
        claim.setIdAssure(contrat.idAssure());
        GarantieDto garantie = policyClient.findFormuleById(contrat.formuleId()).garanties().stream()
                .filter(g -> g.typeSoin() == claim.getTypeSoin())
                .findFirst()
                .orElseThrow(() -> new ConflictException(
                        "Le contrat " + claim.getPolicyId() + " ne couvre pas " + claim.getTypeSoin()));

        BigDecimal montant = claim.getClaimedAmount().multiply(garantie.tauxCouverture())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal reste = garantie.plafondAnnuel().subtract(dejaRembourse(claim)).max(BigDecimal.ZERO);
        return montant.min(reste);
    }

    /** Total deja approuve : meme contrat, meme type de soin, meme annee d'incident. */
    private BigDecimal dejaRembourse(Claim claim) {
        return repository.findByPolicyId(claim.getPolicyId()).stream()
                .filter(c -> !c.getId().equals(claim.getId()))
                .filter(c -> c.getTypeSoin() == claim.getTypeSoin())
                .filter(c -> c.getIncidentDate().getYear() == claim.getIncidentDate().getYear())
                .filter(c -> c.getStatus() == ClaimStatus.APPROVED || c.getStatus() == ClaimStatus.PAID)
                .map(Claim::getApprovedAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void apply(Claim claim, ClaimRequest request) {
        claim.setPolicyId(request.policyId());
        claim.setIncidentDate(request.incidentDate());
        claim.setDescription(request.description());
        claim.setClaimedAmount(request.claimedAmount());
        claim.setTypeSoin(request.typeSoin());
    }
}
