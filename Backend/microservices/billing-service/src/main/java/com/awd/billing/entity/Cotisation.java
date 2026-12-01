package com.awd.billing.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

@Entity
@Table(name = "cotisation",
       uniqueConstraints = @UniqueConstraint(columnNames = {"id_contrat", "periode"}))
public class Cotisation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "id_contrat", nullable = false)
    private Long idContrat;                 // reference vers policy-service (par identifiant)
    @Column(name = "id_assure", nullable = false)
    private String idAssure;                // identifiant Keycloak
    @Column(nullable = false, length = 7)
    private YearMonth periode;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montant;
    @Column(name = "date_echeance", nullable = false)
    private LocalDate dateEcheance;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private StatutCotisation statut = StatutCotisation.EN_ATTENTE;

    public Long getId() { return id; }
    public Long getIdContrat() { return idContrat; }
    public void setIdContrat(Long v) { this.idContrat = v; }
    public String getIdAssure() { return idAssure; }
    public void setIdAssure(String v) { this.idAssure = v; }
    public YearMonth getPeriode() { return periode; }
    public void setPeriode(YearMonth v) { this.periode = v; }
    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal v) { this.montant = v; }
    public LocalDate getDateEcheance() { return dateEcheance; }
    public void setDateEcheance(LocalDate v) { this.dateEcheance = v; }
    public StatutCotisation getStatut() { return statut; }
    public void setStatut(StatutCotisation v) { this.statut = v; }
}
