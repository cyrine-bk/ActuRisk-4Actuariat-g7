package fr.acturisk.risque.modele;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Trace des sinistres approuvés déjà traités (idempotence RabbitMQ + comptage glissant sur 1 an).
 */
@Entity
@Table(name = "sinistre_traite", indexes =
        @Index(name = "idx_sinistre_traite_assure_date", columnList = "id_assure, date_incident"))
public class SinistreTraite {

    @Id
    @Column(name = "id_sinistre")
    private Long idSinistre;

    @Column(name = "id_assure", nullable = false)
    private String idAssure;

    @Column(name = "date_incident", nullable = false)
    private LocalDate dateIncident;

    @Column(name = "date_traitement", nullable = false)
    private LocalDateTime dateTraitement;

    protected SinistreTraite() {}

    public SinistreTraite(Long idSinistre, String idAssure, LocalDate dateIncident) {
        this.idSinistre = idSinistre;
        this.idAssure = idAssure;
        this.dateIncident = dateIncident;
        this.dateTraitement = LocalDateTime.now(ZoneOffset.UTC);
    }

    public Long getIdSinistre() { return idSinistre; }
    public String getIdAssure() { return idAssure; }
    public LocalDate getDateIncident() { return dateIncident; }
    public LocalDateTime getDateTraitement() { return dateTraitement; }
}
