package com.awd.policy.service;

import com.awd.policy.dto.ContratRequest;
import com.awd.policy.dto.ContratResponse;
import com.awd.policy.entity.Contrat;
import com.awd.policy.entity.StatutContrat;
import com.awd.policy.exception.BadRequestException;
import com.awd.policy.exception.ConflictException;
import com.awd.policy.exception.ResourceNotFoundException;
import com.awd.policy.mapper.PolicyMapper;
import com.awd.policy.repository.ContratRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class ContratService {

    private final ContratRepository contratRepository;
    private final FormuleService formuleService;

    public ContratService(ContratRepository contratRepository, FormuleService formuleService) {
        this.contratRepository = contratRepository;
        this.formuleService = formuleService;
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

    /** Un nouveau contrat est toujours cree en BROUILLON. */
    public ContratResponse create(ContratRequest request) {
        verifierDates(request);
        Contrat contrat = new Contrat();
        PolicyMapper.updateEntity(contrat, request, formuleService.getFormule(request.formuleId()));
        contrat.setNumeroContrat(genererNumero());
        contrat.setStatut(StatutContrat.BROUILLON);
        return PolicyMapper.toResponse(contratRepository.save(contrat));
    }

    public ContratResponse update(Long id, ContratRequest request) {
        Contrat contrat = getContrat(id);
        if (contrat.getStatut() == StatutContrat.RESILIE) {
            throw new ConflictException("Contrat " + id + " is RESILIE; it cannot be modified");
        }
        verifierDates(request);
        PolicyMapper.updateEntity(contrat, request, formuleService.getFormule(request.formuleId()));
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
        return PolicyMapper.toResponse(contrat);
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

    private void verifierDates(ContratRequest request) {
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
