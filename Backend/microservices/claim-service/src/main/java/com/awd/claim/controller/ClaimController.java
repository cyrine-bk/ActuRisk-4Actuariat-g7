package com.awd.claim.controller;

import com.awd.claim.dto.ClaimRequest;
import com.awd.claim.model.Claim;
import com.awd.claim.model.ClaimStatus;
import com.awd.claim.security.Appelant;
import com.awd.claim.service.ClaimService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/claims")
@Tag(name = "claim-service", description = "Microservice de declaration et d'instruction des sinistres")
public class ClaimController {

    private final ClaimService service;

    public ClaimController(ClaimService service) {
        this.service = service;
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Declarer un nouveau sinistre")
    @ApiResponse(responseCode = "201", description = "Sinistre cree (statut DECLARED)")
    @ApiResponse(responseCode = "400", description = "Donnees invalides")
    @ApiResponse(responseCode = "404", description = "Contrat introuvable dans policy-service")
    @ApiResponse(responseCode = "409", description = "Contrat non actif")
    @ApiResponse(responseCode = "403", description = "Contrat d'un autre assure")
    @ApiResponse(responseCode = "503", description = "policy-service indisponible")
    public Claim create(@Valid @RequestBody ClaimRequest request) {
        return service.create(request);
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE')")
    @GetMapping
    @Operation(summary = "Lister les sinistres (un assure ne voit que les siens ; filtre optionnel par statut)")
    public List<Claim> findAll(@RequestParam(required = false) ClaimStatus status, Authentication auth) {
        return service.findAll(status, Appelant.idAssureImpose(auth));
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE')")
    @GetMapping("/{id}")
    @Operation(summary = "Consulter un sinistre par son id")
    @ApiResponse(responseCode = "404", description = "Sinistre introuvable")
    public Claim findById(@PathVariable Long id, Authentication auth) {
        Claim claim = service.findById(id);
        String impose = Appelant.idAssureImpose(auth);
        if (impose != null && !impose.equals(claim.getIdAssure())) {
            throw new AccessDeniedException("Ce sinistre appartient a un autre assure");
        }
        return claim;
    }

    @PreAuthorize("hasRole('GESTIONNAIRE')")
    @PutMapping("/{id}")
    @Operation(summary = "Modifier un sinistre")
    @ApiResponse(responseCode = "404", description = "Sinistre introuvable")
    public Claim update(@PathVariable Long id, @Valid @RequestBody ClaimRequest request) {
        return service.update(id, request);
    }

    @PreAuthorize("hasRole('GESTIONNAIRE')")
    @PatchMapping("/{id}/status")
    @Operation(summary = "Instruire un sinistre : changer son statut")
    @ApiResponse(responseCode = "404", description = "Sinistre introuvable")
    public Claim updateStatus(@PathVariable Long id,
                              @RequestParam ClaimStatus status,
                              @Parameter(description = "Montant approuve (optionnel, par defaut = calcule avec la garantie du contrat)")
                              @RequestParam(required = false) BigDecimal approvedAmount) {
        return service.updateStatus(id, status, approvedAmount);
    }

    @PreAuthorize("hasRole('GESTIONNAIRE')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un sinistre")
    @ApiResponse(responseCode = "204", description = "Sinistre supprime")
    @ApiResponse(responseCode = "404", description = "Sinistre introuvable")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
