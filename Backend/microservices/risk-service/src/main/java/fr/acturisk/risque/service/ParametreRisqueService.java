package fr.acturisk.risque.service;

import fr.acturisk.risque.dto.ParametreRisqueDto;
import fr.acturisk.risque.modele.ParametreRisque;
import fr.acturisk.risque.repository.ParametreRisqueRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ParametreRisqueService {
    private final ParametreRisqueRepository parametres;

    public ParametreRisqueService(ParametreRisqueRepository parametres) {
        this.parametres = parametres;
    }

    @Transactional(readOnly = true)
    public List<ParametreRisqueDto> lister() {
        return parametres.findAll(Sort.by("id")).stream().map(ParametreRisqueDto::depuis).toList();
    }

    @Transactional(readOnly = true)
    public ParametreRisqueDto consulter(Long id) {
        return ParametreRisqueDto.depuis(trouver(id));
    }

    public ParametreRisqueDto creer(ParametreRisqueDto.Creation demande) {
        if (parametres.existsByFacteur(demande.facteur())) {
            throw new ParametreRisqueExistantException(demande.facteur());
        }
        var parametre = new ParametreRisque(demande.facteur(), demande.poids(), demande.seuil(), demande.actif());
        try {
            return ParametreRisqueDto.depuis(parametres.saveAndFlush(parametre));
        } catch (DataIntegrityViolationException exception) {
            if (parametres.existsByFacteur(demande.facteur())) {
                throw new ParametreRisqueExistantException(demande.facteur());
            }
            throw exception;
        }
    }

    @Transactional
    public ParametreRisqueDto modifier(Long id, ParametreRisqueDto.Modification demande) {
        var parametre = trouver(id);
        parametre.actualiser(demande.poids(), demande.seuil(), demande.actif());
        return ParametreRisqueDto.depuis(parametre);
    }

    @Transactional
    public void supprimer(Long id) {
        // Suppression logique pour préserver l'historique des paramètres de risque.
        trouver(id).desactiver();
    }

    private ParametreRisque trouver(Long id) {
        return parametres.findById(id).orElseThrow(() ->
                new RessourceIntrouvableException("Paramètre de risque introuvable pour l’identifiant " + id + "."));
    }
}
