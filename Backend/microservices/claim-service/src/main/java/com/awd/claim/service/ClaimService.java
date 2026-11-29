package com.awd.claim.service;

import com.awd.claim.dto.ClaimRequest;
import com.awd.claim.exception.ClaimNotFoundException;
import com.awd.claim.model.Claim;
import com.awd.claim.model.ClaimStatus;
import com.awd.claim.repository.ClaimRepository;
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

    public ClaimService(ClaimRepository repository) {
        this.repository = repository;
    }

    public Claim create(ClaimRequest request) {
        Claim claim = new Claim();
        claim.setClaimNumber("SIN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        claim.setDeclarationDate(LocalDate.now());
        claim.setStatus(ClaimStatus.DECLARED);
        apply(claim, request);
        return repository.save(claim);
    }

    @Transactional(readOnly = true)
    public List<Claim> findAll(ClaimStatus status) {
        return status == null ? repository.findAll() : repository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public Claim findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new ClaimNotFoundException(id));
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
        return repository.save(claim);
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
}
