package com.awd.policy.mapper;

import com.awd.policy.dto.*;
import com.awd.policy.entity.Contrat;
import com.awd.policy.entity.Formule;
import com.awd.policy.entity.Garantie;

public final class PolicyMapper {

    private PolicyMapper() {
    }

    /* ---------- Formule ---------- */

    public static Formule toEntity(FormuleRequest request) {
        Formule formule = new Formule();
        updateEntity(formule, request);
        return formule;
    }

    /** Copie les champs et remplace la liste des garanties. */
    public static void updateEntity(Formule formule, FormuleRequest request) {
        formule.setNom(request.nom().trim());
        formule.setPrimeDeBase(request.primeDeBase());
        formule.setDescription(request.description());
        formule.getGaranties().clear();
        for (GarantieRequest g : request.garanties()) {
            formule.ajouterGarantie(toEntity(g));
        }
    }

    public static FormuleResponse toResponse(Formule formule) {
        return new FormuleResponse(
                formule.getId(),
                formule.getNom(),
                formule.getPrimeDeBase(),
                formule.getDescription(),
                formule.getGaranties().stream().map(PolicyMapper::toResponse).toList());
    }

    /* ---------- Garantie ---------- */

    public static Garantie toEntity(GarantieRequest request) {
        Garantie garantie = new Garantie();
        garantie.setTypeSoin(request.typeSoin());
        garantie.setTauxCouverture(request.tauxCouverture());
        garantie.setPlafondAnnuel(request.plafondAnnuel());
        return garantie;
    }

    public static GarantieResponse toResponse(Garantie garantie) {
        return new GarantieResponse(
                garantie.getId(),
                garantie.getTypeSoin(),
                garantie.getTauxCouverture(),
                garantie.getPlafondAnnuel());
    }

    /* ---------- Contrat ---------- */

    public static void updateEntity(Contrat contrat, ContratRequest request, Formule formule) {
        contrat.setIdAssure(request.idAssure().trim());
        contrat.setDateDebut(request.dateDebut());
        contrat.setDateFin(request.dateFin());
        contrat.setFormule(formule);
        contrat.setPrimeMensuelle(formule.getPrimeDeBase());
    }

    public static ContratResponse toResponse(Contrat contrat) {
        return new ContratResponse(
                contrat.getId(),
                contrat.getNumeroContrat(),
                contrat.getIdAssure(),
                contrat.getDateDebut(),
                contrat.getDateFin(),
                contrat.getPrimeMensuelle(),
                contrat.getScoreRisque(),
                contrat.getStatut(),
                contrat.getFormule().getId(),
                contrat.getFormule().getNom());
    }
}
