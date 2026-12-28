package com.awd.billing.service;

import com.awd.billing.entity.Cotisation;
import com.awd.billing.entity.StatutCotisation;
import com.awd.billing.event.ContratEvent;
import com.awd.billing.event.CotisationImpayeeEvent;
import com.awd.billing.repository.CotisationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** Cotisations mensuelles d'un contrat : creation, annulation et detection des impayes. */
@Service
public class EcheancierService {

    private static final int DUREE_PAR_DEFAUT = 12;

    private final CotisationRepository repository;
    private final ApplicationEventPublisher events;
    private final int delaiJours;

    public EcheancierService(CotisationRepository repository, ApplicationEventPublisher events,
                             @Value("${acturisk.billing.delai-paiement-jours:10}") int delaiJours) {
        this.repository = repository;
        this.events = events;
        this.delaiJours = delaiJours;
    }

    /**
     * Une cotisation par mois, jusqu'a la fin du contrat (12 mois si elle n'est pas fixee).
     * Une periode deja presente est ignoree : message recu deux fois ou contrat reactive sans effet.
     * L'echeance n'est jamais deja depassee a la creation.
     */
    @Transactional
    public int creer(ContratEvent contrat) {
        LocalDate fin = contrat.dateFin() != null ? contrat.dateFin() : contrat.dateDebut().plusMonths(DUREE_PAR_DEFAUT);
        LocalDate aujourdhui = LocalDate.now();
        int nombre = 0;
        for (int i = 0; contrat.dateDebut().plusMonths(i).isBefore(fin); i++) {
            LocalDate debut = contrat.dateDebut().plusMonths(i);
            YearMonth periode = YearMonth.from(debut);
            if (repository.existsByIdContratAndPeriode(contrat.idContrat(), periode)) {
                continue;
            }
            Cotisation c = new Cotisation();
            c.setIdContrat(contrat.idContrat());
            c.setIdAssure(contrat.idAssure());
            c.setPeriode(periode);
            c.setMontant(contrat.primeMensuelle());
            c.setDateEcheance((debut.isAfter(aujourdhui) ? debut : aujourdhui).plusDays(delaiJours));
            c.setStatut(StatutCotisation.EN_ATTENTE);
            repository.save(c);
            nombre++;
        }
        return nombre;
    }

    @Transactional
    public int annuler(Long idContrat) {
        List<Cotisation> enAttente = repository.findByIdContratAndStatut(idContrat, StatutCotisation.EN_ATTENTE);
        enAttente.forEach(c -> c.setStatut(StatutCotisation.ANNULEE));
        return enAttente.size();
    }

    /** Echeance depassee -> IMPAYEE, et cotisation.impayee publie une seule fois. */
    @Scheduled(cron = "${acturisk.billing.impayes.cron:0 0 6 * * *}")
    @Transactional
    public int detecterImpayes() {
        List<Cotisation> enRetard = repository.findByStatutAndDateEcheanceBefore(StatutCotisation.EN_ATTENTE, LocalDate.now());
        for (Cotisation c : enRetard) {
            c.setStatut(StatutCotisation.IMPAYEE);
            events.publishEvent(new CotisationImpayeeEvent(c.getId(), c.getIdContrat())); // envoye par CotisationImpayeeProducer
        }
        return enRetard.size();
    }
}
