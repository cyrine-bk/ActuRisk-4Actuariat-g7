package com.awd.claim.repository;

import com.awd.claim.model.Claim;
import com.awd.claim.model.ClaimStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    List<Claim> findByStatus(ClaimStatus status);

    List<Claim> findByIdAssure(String idAssure);

    List<Claim> findByIdAssureAndStatus(String idAssure, ClaimStatus status);

    List<Claim> findByPolicyId(Long policyId);

    long countByPolicyIdAndStatusIn(Long policyId, Collection<ClaimStatus> statuses);
}
