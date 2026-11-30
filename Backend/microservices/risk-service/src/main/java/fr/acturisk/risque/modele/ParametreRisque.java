package fr.acturisk.risque.modele;

import jakarta.persistence.*;

@Entity
@Table(name = "parametre_risque")
public class ParametreRisque {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private String facteur;

    @Column(nullable = false)
    private double poids;

    @Column(nullable = false)
    private double seuil;

    @Column(nullable = false)
    private boolean actif;

    protected ParametreRisque() {}

    public ParametreRisque(String facteur, double poids, double seuil, boolean actif) {
        this.facteur = facteur;
        actualiser(poids, seuil, actif);
    }

    public void actualiser(double poids, double seuil, boolean actif) {
        this.poids = poids;
        this.seuil = seuil;
        this.actif = actif;
    }

    public void desactiver() {
        this.actif = false;
    }

    public Long getId() { return id; }
    public String getFacteur() { return facteur; }
    public double getPoids() { return poids; }
    public double getSeuil() { return seuil; }
    public boolean isActif() { return actif; }
}
