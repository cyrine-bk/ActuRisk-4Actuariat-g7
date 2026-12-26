package fr.acturisk.risque.service;

import fr.acturisk.risque.evenement.SinistreApprouveEvent;
import fr.acturisk.risque.modele.SinistreTraite;
import fr.acturisk.risque.repository.ProfilRisqueRepository;
import fr.acturisk.risque.repository.SinistreTraiteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;

@Service
public class SinistreRisqueService {

    private final ProfilRisqueRepository profils;
    private final SinistreTraiteRepository sinistresTraites;

    public SinistreRisqueService(ProfilRisqueRepository profils, SinistreTraiteRepository sinistresTraites) {
        this.profils = profils;
        this.sinistresTraites = sinistresTraites;
    }

    /**
     * Enregistre un sinistre approuvé de manière idempotente dans la même transaction
     * que l'insertion dans sinistre_traite (PK idSinistre).
     */
    @Transactional
    public boolean traiterSinistreApprouve(SinistreApprouveEvent event) {
        if (event.idSinistre() == null || event.idAssure() == null || event.idAssure().isBlank()) {
            throw new IllegalArgumentException("Événement sinistre.approuve invalide : idSinistre et idAssure requis.");
        }
        if (sinistresTraites.existsById(event.idSinistre())) {
            return false;
        }
        var profil = profils.findByIdAssure(event.idAssure()).orElseThrow(() ->
                new RessourceIntrouvableException("Profil de risque introuvable pour l’assuré " + event.idAssure() + "."));

        LocalDate dateIncident = event.dateIncident() != null ? event.dateIncident() : LocalDate.now(ZoneOffset.UTC);
        sinistresTraites.saveAndFlush(new SinistreTraite(event.idSinistre(), event.idAssure(), dateIncident));
        profil.enregistrerSinistre(event.dateIncident());
        return true;
    }

    @Transactional(readOnly = true)
    public boolean estDejaTraite(Long idSinistre) {
        return idSinistre != null && sinistresTraites.existsById(idSinistre);
    }
}
