package com.awd.policy.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "garantie")
public class Garantie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_soin", nullable = false, length = 30)
    private TypeSoin typeSoin;

    @Column(name = "taux_couverture", nullable = false)
    private Double tauxCouverture;

    @Column(name = "plafond_annuel", nullable = false, precision = 12, scale = 2)
    private BigDecimal plafondAnnuel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "formule_id")
    private Formule formule;

    public Garantie() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TypeSoin getTypeSoin() {
        return typeSoin;
    }

    public void setTypeSoin(TypeSoin typeSoin) {
        this.typeSoin = typeSoin;
    }

    public Double getTauxCouverture() {
        return tauxCouverture;
    }

    public void setTauxCouverture(Double tauxCouverture) {
        this.tauxCouverture = tauxCouverture;
    }

    public BigDecimal getPlafondAnnuel() {
        return plafondAnnuel;
    }

    public void setPlafondAnnuel(BigDecimal plafondAnnuel) {
        this.plafondAnnuel = plafondAnnuel;
    }

    public Formule getFormule() {
        return formule;
    }

    public void setFormule(Formule formule) {
        this.formule = formule;
    }
}
