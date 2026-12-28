package com.awd.billing.controller;

import com.awd.billing.dto.*;
import com.awd.billing.entity.StatutCotisation;
import com.awd.billing.security.Appelant;
import com.awd.billing.service.CotisationService;
import com.awd.billing.service.EcheancierService;
import com.awd.billing.service.PaiementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cotisations")
@Tag(name = "Cotisations")
public class CotisationController {

    private final CotisationService cotisations;
    private final PaiementService paiements;
    private final EcheancierService echeancier;

    public CotisationController(CotisationService cotisations, PaiementService paiements,
                                EcheancierService echeancier) {
        this.cotisations = cotisations;
        this.paiements = paiements;
        this.echeancier = echeancier;
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE')")
    @GetMapping
    @Operation(summary = "Lister les cotisations (un assure ne voit que les siennes ; filtres optionnels)")
    public List<CotisationResponse> list(@RequestParam(required = false) Long idContrat,
                                         @RequestParam(required = false) String idAssure,
                                         @RequestParam(required = false) StatutCotisation statut,
                                         Authentication auth) {
        String impose = Appelant.idAssureImpose(auth);
        return cotisations.list(idContrat, impose != null ? impose : idAssure, statut);
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE')")
    @GetMapping("/{id}")
    @Operation(summary = "Detail d'une cotisation")
    public CotisationResponse get(@PathVariable Long id, Authentication auth) {
        CotisationResponse cotisation = cotisations.get(id);
        String impose = Appelant.idAssureImpose(auth);
        if (impose != null && !impose.equals(cotisation.idAssure())) {
            throw new AccessDeniedException("Cette cotisation appartient a un autre assure");
        }
        return cotisation;
    }

    @PreAuthorize("hasRole('GESTIONNAIRE')")
    @PostMapping
    @Operation(summary = "Creer une cotisation a la main (l'echeancier est cree par contrat.active)")
    public ResponseEntity<CotisationResponse> create(@Valid @RequestBody CotisationRequest req) {
        CotisationResponse created = cotisations.create(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(created.id());
        return ResponseEntity.created(location).body(created);
    }

    @PreAuthorize("hasRole('GESTIONNAIRE')")
    @PostMapping("/detecter-impayes")
    @Operation(summary = "Lancer tout de suite la detection des impayes (sinon chaque jour a 6 h)")
    public Map<String, Integer> detecterImpayes() {
        return Map.of("impayes", echeancier.detecterImpayes());
    }

    @PreAuthorize("hasRole('ASSURE')")
    @PostMapping("/{id}/paiement")
    @Operation(summary = "Payer une cotisation (201, 402 refuse, 404, 409 deja payee)")
    public ResponseEntity<PaiementResponse> payer(@PathVariable Long id, @Valid @RequestBody PaiementRequest req,
                                                  Authentication auth) {
        get(id, auth); // 404 si absente, 403 si elle appartient a un autre assure
        PaiementResponse p = paiements.payer(id, req);
        return ResponseEntity.created(URI.create("/api/paiements/" + p.id())).body(p);
    }
}
