package com.awd.claim.service;

import com.awd.claim.client.ContratDto;
import com.awd.claim.client.PolicyClient;
import com.awd.claim.dto.ClaimRequest;
import com.awd.claim.exception.ClaimNotFoundException;
import com.awd.claim.exception.InvalidClaimException;
import com.awd.claim.exception.ServiceUnavailableException;
import com.awd.claim.model.Claim;
import com.awd.claim.model.ClaimStatus;
import com.awd.claim.producer.ClaimProducer;
import com.awd.claim.repository.ClaimRepository;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ClaimService {

    private final ClaimRepository repository;
    private final PolicyClient policyClient;   // communication synchrone (Feign)
    private final ClaimProducer claimProducer; // communication asynchrone (RabbitMQ)

    /** Mettre a false pour faire tourner le claim-service sans policy-service. */
    @Value("${claim.policy-check.enabled:true}")
    private boolean policyCheckEnabled;

    public ClaimService(ClaimRepository repository, PolicyClient policyClient, ClaimProducer claimProducer) {
        this.repository = repository;
        this.policyClient = policyClient;
        this.claimProducer = claimProducer;
    }

    /**
     * @param declarant utilisateur Keycloak, transmis par la gateway dans l'en-tete X-User-Name
     */
    public Claim create(ClaimRequest request, String declarant) {
        // 1. Appel SYNCHRONE : le contrat existe-t-il et est-il actif ?
        if (policyCheckEnabled) {
            ContratDto contrat = fetchContrat(request.policyId());
            if (!"ACTIF".equals(contrat.statut())) {
                throw new InvalidClaimException("Le contrat " + request.policyId()
                        + " n'est pas actif (statut : " + contrat.statut() + ")");
            }
        }

        // 2. Enregistrement en base
        Claim claim = new Claim();
        claim.setClaimNumber("SIN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        claim.setDeclarationDate(LocalDate.now());
        claim.setStatus(ClaimStatus.DECLARED);
        apply(claim, request);
        Claim saved = repository.save(claim);

        // 3. Message ASYNCHRONE : les autres services sont prevenus via RabbitMQ
        claimProducer.notifierDeclaration(saved, declarant);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Claim> findAll(ClaimStatus status) {
        return status == null ? repository.findAll() : repository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public Claim findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new ClaimNotFoundException(id));
    }

    /** Appel synchrone a la demande : details du contrat rattache au sinistre. */
    @Transactional(readOnly = true)
    public ContratDto findContratOf(Long claimId) {
        Claim claim = findById(claimId);
        return fetchContrat(claim.getPolicyId());
    }

    public Claim update(Long id, ClaimRequest request) {
        Claim claim = findById(id);
        apply(claim, request);
        return repository.save(claim);
    }

    public Claim updateStatus(Long id, ClaimStatus status, BigDecimal approvedAmount) {
        Claim claim = findById(id);
        claim.setStatus(status);
        if (status == ClaimStatus.APPROVED || status == ClaimStatus.PAID) {
            // Par defaut, le montant approuve = montant reclame
            claim.setApprovedAmount(approvedAmount != null ? approvedAmount : claim.getClaimedAmount());
        } else if (status == ClaimStatus.REJECTED) {
            claim.setApprovedAmount(BigDecimal.ZERO);
        }
        Claim saved = repository.save(claim);
        claimProducer.notifierChangementStatut(saved);
        return saved;
    }

    public void delete(Long id) {
        repository.delete(findById(id));
    }

    private void apply(Claim claim, ClaimRequest request) {
        claim.setPolicyId(request.policyId());
        claim.setIncidentDate(request.incidentDate());
        claim.setDescription(request.description());
        claim.setClaimedAmount(request.claimedAmount());
    }

    // ---------------------------------------------------------------- appel Feign

    private ContratDto fetchContrat(Long policyId) {
        try {
            return policyClient.getContrat(policyId);
        } catch (FeignException.NotFound e) {
            throw new InvalidClaimException("Contrat introuvable dans policy-service : " + policyId);
        } catch (FeignException e) {
            if (e.status() <= 0) {
                throw new ServiceUnavailableException("policy-service est injoignable");
            }
            throw new ServiceUnavailableException("policy-service a refuse la requete (HTTP " + e.status() + ")");
        }
    }
}
