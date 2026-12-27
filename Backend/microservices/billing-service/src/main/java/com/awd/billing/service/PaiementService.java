package com.awd.billing.service;

import com.awd.billing.dto.PaiementRequest;
import com.awd.billing.dto.PaiementResponse;
import com.awd.billing.entity.*;
import com.awd.billing.event.SinistreApprouveEvent;
import com.awd.billing.exception.ConflictException;
import com.awd.billing.exception.PaymentRefusedException;
import com.awd.billing.exception.ResourceNotFoundException;
import com.awd.billing.repository.CotisationRepository;
import com.awd.billing.repository.PaiementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PaiementService {

    private final PaiementRepository paiementRepository;
    private final CotisationRepository cotisationRepository;

    public PaiementService(PaiementRepository paiementRepository, CotisationRepository cotisationRepository) {
        this.paiementRepository = paiementRepository;
        this.cotisationRepository = cotisationRepository;
    }

    /** Paie une cotisation. En cas de refus, le paiement ECHOUE est conserve (noRollbackFor) puis 402. */
    @Transactional(noRollbackFor = PaymentRefusedException.class)
    public PaiementResponse payer(Long idCotisation, PaiementRequest req) {
        Cotisation c = cotisationRepository.findById(idCotisation)
                .orElseThrow(() -> new ResourceNotFoundException("Cotisation " + idCotisation + " introuvable"));
        if (c.getStatut() == StatutCotisation.PAYEE || c.getStatut() == StatutCotisation.ANNULEE) {
            throw new ConflictException("La cotisation " + idCotisation + " est deja " + c.getStatut());
        }
        Paiement p = new Paiement();
        p.setIdCotisation(c.getId());
        p.setIdAssure(c.getIdAssure());
        p.setMontant(c.getMontant());
        p.setSens(SensPaiement.ENCAISSEMENT);
        p.setMoyen(req.moyen());
        p.setDatePaiement(LocalDateTime.now());

        if (Boolean.TRUE.equals(req.simulerRefus())) {
            p.setStatut(StatutPaiement.ECHOUE);
            paiementRepository.save(p);
            throw new PaymentRefusedException("Paiement refuse pour la cotisation " + idCotisation);
        }
        p.setStatut(StatutPaiement.REUSSI);
        c.setStatut(StatutCotisation.PAYEE);
        cotisationRepository.save(c);
        return PaiementResponse.from(paiementRepository.save(p));
    }

    /** @return false si ce sinistre est deja rembourse (message recu deux fois) */
    @Transactional
    public boolean rembourser(SinistreApprouveEvent event) {
        if (paiementRepository.existsByIdSinistre(event.idSinistre())) {
            return false;
        }
        Paiement p = new Paiement();
        p.setIdSinistre(event.idSinistre());
        p.setIdAssure(event.idAssure());
        p.setMontant(event.montant());
        p.setSens(SensPaiement.REMBOURSEMENT);
        p.setMoyen(MoyenPaiement.VIREMENT);
        p.setDatePaiement(LocalDateTime.now());
        p.setStatut(StatutPaiement.REUSSI);
        paiementRepository.save(p);
        return true;
    }

    @Transactional(readOnly = true)
    public List<PaiementResponse> list(String idAssure, SensPaiement sens) {
        return paiementRepository.search(idAssure, sens).stream().map(PaiementResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PaiementResponse get(Long id) {
        return paiementRepository.findById(id).map(PaiementResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Paiement " + id + " introuvable"));
    }
}
