package com.awd.policy.service;

import com.awd.policy.client.ScoringClient;
import com.awd.policy.dto.ContratRequest;
import com.awd.policy.dto.ContratResponse;
import com.awd.policy.dto.DevisRequest;
import com.awd.policy.dto.DevisResponse;
import com.awd.policy.entity.Contrat;
import com.awd.policy.entity.StatutContrat;
import com.awd.policy.event.ContratEvent;
import com.awd.policy.exception.BadRequestException;
import com.awd.policy.exception.ConflictException;
import com.awd.policy.exception.ResourceNotFoundException;
import com.awd.policy.mapper.PolicyMapper;
import com.awd.policy.repository.ContratRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class ContratService {

    private final ContratRepository contratRepository;
    private final FormuleService formuleService;
    private final ApplicationEventPublisher events;
    private final ScoringClient scoringClient;

    public ContratService(ContratRepository contratRepository, FormuleService formuleService,
                          ApplicationEventPublisher events, ScoringClient scoringClient) {
        this.contratRepository = contratRepository;
        this.formuleService = formuleService;
        this.events = events;
        this.scoringClient = scoringClient;
    }

    /** Liste les contrats, filtres optionnels sur l'assure et le statut. */
    @Transactional(readOnly = true)
    public List<ContratResponse> search(String idAssure, StatutContrat statut) {
        String filtre = (idAssure == null || idAssure.isBlank()) ? null : idAssure.trim();
        return contratRepository.search(filtre, statut).stream().map(PolicyMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ContratResponse findById(Long id) {
        return PolicyMapper.toResponse(getContrat(id));
    }

    /** Un nouveau contrat est toujours cree en BROUILLON, avec la prime ajustee par predictive-scoring. */
    public ContratResponse create(ContratRequest request) {
        verifierDemande(request);
        Contrat contrat = new Contrat();
        PolicyMapper.updateEntity(contrat, request, formuleService.getFormule(request.formuleId()));
        ajusterPrime(contrat);
        contrat.setNumeroContrat(genererNumero());
        contrat.setStatut(StatutContrat.BROUILLON);
        return PolicyMapper.toResponse(contratRepository.save(contrat));
    }

    public ContratResponse update(Long id, ContratRequest request) {
        Contrat contrat = getContrat(id);
        if (contrat.getStatut() == StatutContrat.RESILIE) {
            throw new ConflictException("Contrat " + id + " is RESILIE; it cannot be modified");
        }
        verifierDemande(request);
        PolicyMapper.updateEntity(contrat, request, formuleService.getFormule(request.formuleId()));
        ajusterPrime(contrat);
        return PolicyMapper.toResponse(contrat);
    }

    /** Change le statut en respectant le cycle de vie du contrat. */
    public ContratResponse changerStatut(Long id, StatutContrat nouveau) {
        Contrat contrat = getContrat(id);
        StatutContrat actuel = contrat.getStatut();
        if (!transitionsPossibles(actuel).contains(nouveau)) {
            throw new ConflictException("Transition " + actuel + " -> " + nouveau + " is not allowed");
        }
        contrat.setStatut(nouveau);
        if (nouveau == StatutContrat.ACTIF || nouveau == StatutContrat.RESILIE) {
            events.publishEvent(ContratEvent.of(contrat, actuel)); // envoye a RabbitMQ par ContratProducer
        }
        return PolicyMapper.toResponse(contrat);
    }

    /**
     * Suspend un contrat ACTIF. Sinon ne fait rien : un message recu deux fois est sans effet.
     * @return true si le contrat vient d'etre suspendu
     */
    public boolean suspendrePourImpaye(Long id) {
        Contrat contrat = getContrat(id);
        if (contrat.getStatut() != StatutContrat.ACTIF) {
            return false;
        }
        contrat.setStatut(StatutContrat.SUSPENDU);
        return true;
    }

    /** Seul un contrat en BROUILLON peut etre supprime ; sinon il faut le resilier. */
    public void delete(Long id) {
        Contrat contrat = getContrat(id);
        if (contrat.getStatut() != StatutContrat.BROUILLON) {
            throw new ConflictException("Only a BROUILLON contrat can be deleted; use statut RESILIE instead");
        }
        contratRepository.delete(contrat);
    }

    private Set<StatutContrat> transitionsPossibles(StatutContrat actuel) {
        return switch (actuel) {
            case BROUILLON -> Set.of(StatutContrat.ACTIF, StatutContrat.RESILIE);
            case ACTIF -> Set.of(StatutContrat.SUSPENDU, StatutContrat.RESILIE);
            case SUSPENDU -> Set.of(StatutContrat.ACTIF, StatutContrat.RESILIE);
            case RESILIE -> Set.of();
        };
    }

    /** Prime de base de la formule -> prime ajustee selon le score de l'assure (appel OpenFeign). */
    private void ajusterPrime(Contrat contrat) {
        DevisResponse devis = scoringClient.calculerDevis(new DevisRequest(contrat.getIdAssure(),
                contrat.getFormule().getId(), contrat.getFormule().getPrimeDeBase()));
        contrat.setPrimeMensuelle(devis.primeAjustee().setScale(2, RoundingMode.HALF_UP));
        contrat.setScoreRisque(devis.scoreUtilise());
    }

    private void verifierDemande(ContratRequest request) {
        if (request.idAssure() == null || request.idAssure().isBlank()) {
            throw new BadRequestException("idAssure is required");
        }
        if (request.dateFin() != null && !request.dateFin().isAfter(request.dateDebut())) {
            throw new BadRequestException("dateFin must be after dateDebut");
        }
    }

    private String genererNumero() {
        return "CTR-" + LocalDate.now().getYear() + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private Contrat getContrat(Long id) {
        return contratRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contrat", id));
    }
}
