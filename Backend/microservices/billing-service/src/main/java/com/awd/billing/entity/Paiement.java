package com.awd.billing.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "paiement")
public class Paiement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "id_cotisation")
    private Long idCotisation;              // renseigne pour un ENCAISSEMENT
    @Column(name = "id_sinistre", unique = true)
    private Long idSinistre;                // renseigne pour un REMBOURSEMENT (claim-service)
    @Column(name = "id_assure", nullable = false)
    private String idAssure;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montant;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private SensPaiement sens;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private MoyenPaiement moyen;
    @Column(name = "date_paiement", nullable = false)
    private LocalDateTime datePaiement = LocalDateTime.now();
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private StatutPaiement statut;

    public Long getId() { return id; }
    public Long getIdCotisation() { return idCotisation; }
    public void setIdCotisation(Long v) { this.idCotisation = v; }
    public Long getIdSinistre() { return idSinistre; }
    public void setIdSinistre(Long v) { this.idSinistre = v; }
    public String getIdAssure() { return idAssure; }
    public void setIdAssure(String v) { this.idAssure = v; }
    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal v) { this.montant = v; }
    public SensPaiement getSens() { return sens; }
    public void setSens(SensPaiement v) { this.sens = v; }
    public MoyenPaiement getMoyen() { return moyen; }
    public void setMoyen(MoyenPaiement v) { this.moyen = v; }
    public LocalDateTime getDatePaiement() { return datePaiement; }
    public void setDatePaiement(LocalDateTime v) { this.datePaiement = v; }
    public StatutPaiement getStatut() { return statut; }
    public void setStatut(StatutPaiement v) { this.statut = v; }
}
