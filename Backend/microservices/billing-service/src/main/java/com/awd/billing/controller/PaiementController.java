package com.awd.billing.controller;

import com.awd.billing.dto.PaiementResponse;
import com.awd.billing.entity.SensPaiement;
import com.awd.billing.security.Appelant;
import com.awd.billing.service.PaiementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/paiements")
@Tag(name = "Paiements")
public class PaiementController {

    private final PaiementService service;

    public PaiementController(PaiementService service) { this.service = service; }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE')")
    @GetMapping
    @Operation(summary = "Lister les paiements (un assure ne voit que les siens ; filtres optionnels)")
    public List<PaiementResponse> list(@RequestParam(required = false) String idAssure,
                                       @RequestParam(required = false) SensPaiement sens,
                                       Authentication auth) {
        String impose = Appelant.idAssureImpose(auth);
        return service.list(impose != null ? impose : idAssure, sens);
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE')")
    @GetMapping("/{id}")
    @Operation(summary = "Detail d'un paiement")
    public PaiementResponse get(@PathVariable Long id, Authentication auth) {
        PaiementResponse paiement = service.get(id);
        String impose = Appelant.idAssureImpose(auth);
        if (impose != null && !impose.equals(paiement.idAssure())) {
            throw new AccessDeniedException("Ce paiement appartient a un autre assure");
        }
        return paiement;
    }
}
