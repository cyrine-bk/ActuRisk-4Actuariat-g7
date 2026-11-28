package com.awd.policy.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "formule")
public class Formule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String nom;

    @Column(name = "prime_de_base", nullable = false, precision = 10, scale = 2)
    private BigDecimal primeDeBase;

    @Column(length = 500)
    private String description;

    @OneToMany(mappedBy = "formule", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Garantie> garanties = new ArrayList<>();

    public Formule() {
    }

    public void ajouterGarantie(Garantie garantie) {
        garantie.setFormule(this);
        garanties.add(garantie);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public BigDecimal getPrimeDeBase() {
        return primeDeBase;
    }

    public void setPrimeDeBase(BigDecimal primeDeBase) {
        this.primeDeBase = primeDeBase;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<Garantie> getGaranties() {
        return garanties;
    }

    public void setGaranties(List<Garantie> garanties) {
        this.garanties = garanties;
    }
}
