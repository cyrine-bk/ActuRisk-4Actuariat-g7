package com.awd.claim.controller;

import com.awd.claim.client.ContratDto;
import com.awd.claim.dto.ClaimRequest;
import com.awd.claim.model.Claim;
import com.awd.claim.model.ClaimStatus;
import com.awd.claim.service.ClaimService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Declarer un nouveau sinistre",
            description = "Appelle policy-service (Feign) pour verifier que le contrat est ACTIF, "
                    + "puis publie un message dans RabbitMQ (claimQueue).")
    @ApiResponse(responseCode = "201", description = "Sinistre cree (statut DECLARED)")
    @ApiResponse(responseCode = "400", description = "Donnees invalides")
    @ApiResponse(responseCode = "422", description = "Contrat introuvable ou non actif")
    @ApiResponse(responseCode = "503", description = "policy-service indisponible (fallback)")
    public Claim create(@Valid @RequestBody ClaimRequest request,
                        @Parameter(hidden = true)
                        @RequestHeader(value = "X-User-Name", defaultValue = "anonyme") String declarant) {
        return service.create(request, declarant);
    }

    @GetMapping
    @Operation(summary = "Lister les sinistres (filtre optionnel par statut)")
    public List<Claim> findAll(@RequestParam(required = false) ClaimStatus status) {
        return service.findAll(status);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un sinistre par son id")
    @ApiResponse(responseCode = "404", description = "Sinistre introuvable")
    public Claim findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @GetMapping("/{id}/contrat")
    @Operation(summary = "Consulter le contrat rattache au sinistre",
            description = "Communication synchrone : appel Feign a policy-service (decouvert via Eureka).")
    @ApiResponse(responseCode = "404", description = "Sinistre introuvable")
    @ApiResponse(responseCode = "503", description = "policy-service indisponible (fallback)")
    public ContratDto findContrat(@PathVariable Long id) {
        return service.findContratOf(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un sinistre")
    @ApiResponse(responseCode = "404", description = "Sinistre introuvable")
    public Claim update(@PathVariable Long id, @Valid @RequestBody ClaimRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Instruire un sinistre : changer son statut",
            description = "Publie un message dans RabbitMQ (claimQueue).")
    @ApiResponse(responseCode = "404", description = "Sinistre introuvable")
    public Claim updateStatus(@PathVariable Long id,
                              @RequestParam ClaimStatus status,
                              @Parameter(description = "Montant approuve (optionnel, par defaut = montant reclame)")
                              @RequestParam(required = false) BigDecimal approvedAmount) {
        return service.updateStatus(id, status, approvedAmount);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un sinistre")
    @ApiResponse(responseCode = "204", description = "Sinistre supprime")
    @ApiResponse(responseCode = "404", description = "Sinistre introuvable")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
