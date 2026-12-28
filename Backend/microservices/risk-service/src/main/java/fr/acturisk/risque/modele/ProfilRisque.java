package fr.acturisk.risque.modele;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "profil_risque", uniqueConstraints =
        @UniqueConstraint(name = "uk_profil_risque_id_assure", columnNames = "id_assure"))
public class ProfilRisque {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_assure", nullable = false, updatable = false)
    private String idAssure;

    @Column(nullable = false)
    private LocalDate dateNaissance;

    @Column(nullable = false)
    private int tailleCm;

    @Column(nullable = false)
    private double poidsKg;

    @Column(nullable = false)
    private boolean fumeur;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NiveauActivite niveauActivite;

    @Column(name = "nombre_sinistres", nullable = false, columnDefinition = "integer default 0")
    private int nombreSinistres = 0;

    @Column(name = "dernier_sinistre_date")
    private LocalDate dernierSinistreDate;

    @Column(name = "date_mise_a_jour", nullable = false)
    private LocalDateTime dateMiseAJour;

    protected ProfilRisque() {}

    public ProfilRisque(String idAssure) {
        this.idAssure = idAssure;
    }

    public void actualiser(LocalDate dateNaissance, int tailleCm, double poidsKg,
                           boolean fumeur, NiveauActivite niveauActivite) {
        this.dateNaissance = dateNaissance;
        this.tailleCm = tailleCm;
        this.poidsKg = poidsKg;
        this.fumeur = fumeur;
        this.niveauActivite = niveauActivite;
        this.dateMiseAJour = LocalDateTime.now(ZoneOffset.UTC);
    }

    /** Enregistre un sinistre approuvé sans faire reculer la date si les événements arrivent hors ordre. */
    public void enregistrerSinistre(LocalDate dateIncident) {
        this.nombreSinistres++;
        if (dateIncident != null && (this.dernierSinistreDate == null || dateIncident.isAfter(this.dernierSinistreDate))) {
            this.dernierSinistreDate = dateIncident;
        }
        this.dateMiseAJour = LocalDateTime.now(ZoneOffset.UTC);
    }

    public Long getId() { return id; }
    public String getIdAssure() { return idAssure; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public int getTailleCm() { return tailleCm; }
    public double getPoidsKg() { return poidsKg; }
    public boolean isFumeur() { return fumeur; }
    public NiveauActivite getNiveauActivite() { return niveauActivite; }
    public int getNombreSinistres() { return nombreSinistres; }
    public LocalDate getDernierSinistreDate() { return dernierSinistreDate; }
    public LocalDateTime getDateMiseAJour() { return dateMiseAJour; }
}
