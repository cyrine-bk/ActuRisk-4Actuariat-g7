package com.awd.claim.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "claims")
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Numero metier genere automatiquement, ex : SIN-3F9A1C2B */
    @Column(nullable = false, unique = true, updatable = false)
    private String claimNumber;

    /** Identifiant du contrat (policy-service) concerne par le sinistre */
    @Column(nullable = false)
    private Long policyId;

    /** Assure du contrat, copie depuis policy-service. Vide pour les anciens sinistres. */
    @Column(length = 100)
    private String idAssure;

    @Column(nullable = false)
    private LocalDate incidentDate;

    @Column(nullable = false)
    private LocalDate declarationDate;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal claimedAmount;

    @Column(precision = 12, scale = 2)
    private BigDecimal approvedAmount;

    /** Vide pour les sinistres declares avant l'ajout de ce champ. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private TypeSoin typeSoin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ClaimStatus status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getClaimNumber() { return claimNumber; }
    public void setClaimNumber(String claimNumber) { this.claimNumber = claimNumber; }

    public Long getPolicyId() { return policyId; }
    public void setPolicyId(Long policyId) { this.policyId = policyId; }

    public String getIdAssure() { return idAssure; }
    public void setIdAssure(String idAssure) { this.idAssure = idAssure; }

    public LocalDate getIncidentDate() { return incidentDate; }
    public void setIncidentDate(LocalDate incidentDate) { this.incidentDate = incidentDate; }

    public LocalDate getDeclarationDate() { return declarationDate; }
    public void setDeclarationDate(LocalDate declarationDate) { this.declarationDate = declarationDate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getClaimedAmount() { return claimedAmount; }
    public void setClaimedAmount(BigDecimal claimedAmount) { this.claimedAmount = claimedAmount; }

    public BigDecimal getApprovedAmount() { return approvedAmount; }
    public void setApprovedAmount(BigDecimal approvedAmount) { this.approvedAmount = approvedAmount; }

    public TypeSoin getTypeSoin() { return typeSoin; }
    public void setTypeSoin(TypeSoin typeSoin) { this.typeSoin = typeSoin; }

    public ClaimStatus getStatus() { return status; }
    public void setStatus(ClaimStatus status) { this.status = status; }
}
