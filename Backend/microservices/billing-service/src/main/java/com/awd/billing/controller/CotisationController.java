package com.awd.billing.controller;

import com.awd.billing.dto.*;
import com.awd.billing.entity.StatutCotisation;
import com.awd.billing.service.CotisationService;
import com.awd.billing.service.PaiementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/cotisations")
@Tag(name = "Cotisations")
public class CotisationController {

    private final CotisationService cotisations;
    private final PaiementService paiements;

    public CotisationController(CotisationService cotisations, PaiementService paiements) {
        this.cotisations = cotisations;
        this.paiements = paiements;
    }

    @GetMapping
    @Operation(summary = "Lister les cotisations (filtres optionnels)")
    public List<CotisationResponse> list(@RequestParam(required = false) Long idContrat,
                                         @RequestParam(required = false) String idAssure,
                                         @RequestParam(required = false) StatutCotisation statut) {
        return cotisations.list(idContrat, idAssure, statut);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detail d'une cotisation")
    public CotisationResponse get(@PathVariable Long id) { return cotisations.get(id); }

    @PostMapping
    @Operation(summary = "Creer une cotisation (temporaire, avant l'evenement contrat.active)")
    public ResponseEntity<CotisationResponse> create(@Valid @RequestBody CotisationRequest req) {
        CotisationResponse created = cotisations.create(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(created.id());
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/{id}/paiement")
    @Operation(summary = "Payer une cotisation (201, 402 refuse, 404, 409 deja payee)")
    public ResponseEntity<PaiementResponse> payer(@PathVariable Long id, @Valid @RequestBody PaiementRequest req) {
        PaiementResponse p = paiements.payer(id, req);
        return ResponseEntity.created(URI.create("/api/paiements/" + p.id())).body(p);
    }
}
