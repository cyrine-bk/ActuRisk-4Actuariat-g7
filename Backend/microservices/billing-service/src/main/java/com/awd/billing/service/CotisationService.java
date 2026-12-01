package com.awd.billing.service;

import com.awd.billing.dto.CotisationRequest;
import com.awd.billing.dto.CotisationResponse;
import com.awd.billing.entity.Cotisation;
import com.awd.billing.entity.StatutCotisation;
import com.awd.billing.exception.ConflictException;
import com.awd.billing.exception.ResourceNotFoundException;
import com.awd.billing.repository.CotisationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CotisationService {

    private final CotisationRepository repository;

    public CotisationService(CotisationRepository repository) { this.repository = repository; }

    @Transactional(readOnly = true)
    public List<CotisationResponse> list(Long idContrat, String idAssure, StatutCotisation statut) {
        return repository.search(idContrat, idAssure, statut).stream().map(CotisationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CotisationResponse get(Long id) {
        return CotisationResponse.from(repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cotisation " + id + " introuvable")));
    }

    @Transactional
    public CotisationResponse create(CotisationRequest req) {
        if (repository.existsByIdContratAndPeriode(req.idContrat(), req.periode())) {
            throw new ConflictException("Une cotisation existe deja pour le contrat " + req.idContrat()
                    + " et la periode " + req.periode());
        }
        Cotisation c = new Cotisation();
        c.setIdContrat(req.idContrat());
        c.setIdAssure(req.idAssure());
        c.setPeriode(req.periode());
        c.setMontant(req.montant());
        c.setDateEcheance(req.dateEcheance());
        c.setStatut(StatutCotisation.EN_ATTENTE);
        return CotisationResponse.from(repository.save(c));
    }
}
