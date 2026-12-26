package fr.acturisk.risque.service;

import fr.acturisk.risque.dto.ProfilRisqueDto;
import fr.acturisk.risque.modele.ProfilRisque;
import fr.acturisk.risque.repository.ProfilRisqueRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProfilRisqueService {
    private final ProfilRisqueRepository profils;

    public ProfilRisqueService(ProfilRisqueRepository profils) {
        this.profils = profils;
    }

    public ProfilRisqueDto creer(ProfilRisqueDto.Creation demande) {
        if (profils.existsByIdAssure(demande.idAssure())) {
            throw new ProfilRisqueExistantException(demande.idAssure());
        }
        var profil = new ProfilRisque(demande.idAssure());
        actualiser(profil, demande.modification());
        try {
            return ProfilRisqueDto.depuis(profils.saveAndFlush(profil));
        } catch (DataIntegrityViolationException exception) {
            // La transaction du dépôt a déjà été annulée. Une autre requête a pu créer le profil.
            if (profils.existsByIdAssure(demande.idAssure())) {
                throw new ProfilRisqueExistantException(demande.idAssure());
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<ProfilRisqueDto> lister() {
        return profils.findAll(Sort.by("id")).stream().map(ProfilRisqueDto::depuis).toList();
    }

    @Transactional(readOnly = true)
    public List<ProfilRisqueDto> listerPourAssure(String idAssure) {
        return profils.findByIdAssure(idAssure).map(ProfilRisqueDto::depuis).stream().toList();
    }

    @Transactional(readOnly = true)
    public ProfilRisqueDto consulter(String idAssure) {
        return ProfilRisqueDto.depuis(trouver(idAssure));
    }

    @Transactional
    public ProfilRisqueDto modifier(String idAssure, ProfilRisqueDto.Modification demande) {
        var profil = trouver(idAssure);
        actualiser(profil, demande);
        return ProfilRisqueDto.depuis(profil);
    }

    @Transactional
    public void supprimer(String idAssure) {
        profils.delete(trouver(idAssure));
    }

    private ProfilRisque trouver(String idAssure) {
        return profils.findByIdAssure(idAssure).orElseThrow(() ->
                new RessourceIntrouvableException("Profil de risque introuvable pour l’assuré " + idAssure + "."));
    }

    private void actualiser(ProfilRisque profil, ProfilRisqueDto.Modification demande) {
        profil.actualiser(demande.dateNaissance(), demande.tailleCm(), demande.poidsKg(),
                demande.fumeur(), demande.niveauActivite());
    }
}
