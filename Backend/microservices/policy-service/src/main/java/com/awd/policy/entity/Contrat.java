package com.awd.policy.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "contrat")
public class Contrat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero_contrat", nullable = false, unique = true, length = 30)
    private String numeroContrat;

    /** Identifiant de l'assure dans Keycloak. */
    @Column(name = "id_assure", nullable = false, length = 100)
    private String idAssure;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin")
    private LocalDate dateFin;

    @Column(name = "prime_mensuelle", nullable = false, precision = 10, scale = 2)
    private BigDecimal primeMensuelle;

    @Column(name = "score_risque")
    private Double scoreRisque;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutContrat statut;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "formule_id")
    private Formule formule;

    public Contrat() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumeroContrat() {
        return numeroContrat;
    }

    public void setNumeroContrat(String numeroContrat) {
        this.numeroContrat = numeroContrat;
    }

    public String getIdAssure() {
        return idAssure;
    }

    public void setIdAssure(String idAssure) {
        this.idAssure = idAssure;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDate dateDebut) {
        this.dateDebut = dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDate dateFin) {
        this.dateFin = dateFin;
    }

    public BigDecimal getPrimeMensuelle() {
        return primeMensuelle;
    }

    public void setPrimeMensuelle(BigDecimal primeMensuelle) {
        this.primeMensuelle = primeMensuelle;
    }

    public Double getScoreRisque() {
        return scoreRisque;
    }

    public void setScoreRisque(Double scoreRisque) {
        this.scoreRisque = scoreRisque;
    }

    public StatutContrat getStatut() {
        return statut;
    }

    public void setStatut(StatutContrat statut) {
        this.statut = statut;
    }

    public Formule getFormule() {
        return formule;
    }

    public void setFormule(Formule formule) {
        this.formule = formule;
    }
}
