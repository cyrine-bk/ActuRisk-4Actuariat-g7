package fr.acturisk.risque.modele;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Données d'affichage issues du jeton de l'assuré, indépendantes du dossier médical. */
@Entity
@Table(name = "identite_assure")
public class IdentiteAssure {
    @Id
    @Column(name = "id_assure", updatable = false)
    private String idAssure;
    private String prenom;
    private String nom;
    private String username;

    protected IdentiteAssure() {}

    public IdentiteAssure(String idAssure, String prenom, String nom, String username) {
        this.idAssure = idAssure;
        this.prenom = prenom;
        this.nom = nom;
        this.username = username;
    }

    public String getIdAssure() { return idAssure; }
    public String getPrenom() { return prenom; }
    public String getNom() { return nom; }
    public String getUsername() { return username; }
}
