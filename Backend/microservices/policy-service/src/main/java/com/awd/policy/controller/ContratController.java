package com.awd.policy.controller;

import com.awd.policy.dto.ContratRequest;
import com.awd.policy.dto.ContratResponse;
import com.awd.policy.dto.StatutRequest;
import com.awd.policy.entity.StatutContrat;
import com.awd.policy.security.Appelant;
import com.awd.policy.service.ContratService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/contrats")
@Tag(name = "Contrats", description = "Souscription et cycle de vie des contrats")
public class ContratController {

    private final ContratService contratService;

    public ContratController(ContratService contratService) {
        this.contratService = contratService;
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE')")
    @GetMapping
    @Operation(summary = "Lister les contrats", description = "Un assure ne voit que ses contrats. Filtres optionnels : idAssure et statut.")
    @ApiResponse(responseCode = "200", description = "Liste des contrats")
    public List<ContratResponse> search(
            @Parameter(description = "Identifiant Keycloak de l'assure", example = "a1b2c3d4-assure-01")
            @RequestParam(required = false) String idAssure,
            @Parameter(description = "Statut du contrat", example = "ACTIF")
            @RequestParam(required = false) StatutContrat statut,
            Authentication auth) {
        String impose = Appelant.idAssureImpose(auth);
        return contratService.search(impose != null ? impose : idAssure, statut);
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE')")
    @GetMapping("/{id}")
    @Operation(summary = "Consulter un contrat par son id")
    @ApiResponse(responseCode = "200", description = "Contrat trouve")
    @ApiResponse(responseCode = "404", description = "Contrat introuvable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ContratResponse findById(@Parameter(description = "Id du contrat", example = "1") @PathVariable Long id,
                                    Authentication auth) {
        ContratResponse contrat = contratService.findById(id);
        String impose = Appelant.idAssureImpose(auth);
        if (impose != null && !impose.equals(contrat.idAssure())) {
            throw new AccessDeniedException("Ce contrat appartient a un autre assure");
        }
        return contrat;
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE')")
    @PostMapping
    @Operation(summary = "Souscrire un contrat", description = "Le contrat est cree en BROUILLON ; la prime de la formule est ajustee par predictive-scoring. Pour un assure, idAssure est lu dans le jeton.")
    @ApiResponse(responseCode = "201", description = "Contrat cree")
    @ApiResponse(responseCode = "422", description = "Profil de risque manquant",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "predictive-scoring indisponible",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "400", description = "Donnees invalides",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Formule introuvable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<ContratResponse> create(@Valid @RequestBody ContratRequest request, Authentication auth) {
        String impose = Appelant.idAssureImpose(auth);
        ContratResponse created = contratService.create(impose != null ? request.avecIdAssure(impose) : request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PreAuthorize("hasRole('GESTIONNAIRE')")
    @PutMapping("/{id}")
    @Operation(summary = "Modifier un contrat", description = "Refuse (409) si le contrat est RESILIE.")
    @ApiResponse(responseCode = "200", description = "Contrat modifie")
    @ApiResponse(responseCode = "400", description = "Donnees invalides",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Contrat ou formule introuvable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Contrat resilie",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ContratResponse update(@Parameter(description = "Id du contrat", example = "1") @PathVariable Long id,
                                  @Valid @RequestBody ContratRequest request) {
        return contratService.update(id, request);
    }

    @PreAuthorize("hasRole('GESTIONNAIRE')")
    @PatchMapping("/{id}/statut")
    @Operation(summary = "Changer le statut d'un contrat",
            description = "BROUILLON -> ACTIF/RESILIE, ACTIF -> SUSPENDU/RESILIE, SUSPENDU -> ACTIF/RESILIE.")
    @ApiResponse(responseCode = "200", description = "Statut modifie")
    @ApiResponse(responseCode = "400", description = "Statut invalide",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Contrat introuvable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Transition interdite",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ContratResponse changerStatut(@Parameter(description = "Id du contrat", example = "1") @PathVariable Long id,
                                         @Valid @RequestBody StatutRequest request) {
        return contratService.changerStatut(id, request.statut());
    }

    @PreAuthorize("hasRole('GESTIONNAIRE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un contrat", description = "Possible seulement en BROUILLON.")
    @ApiResponse(responseCode = "204", description = "Contrat supprime")
    @ApiResponse(responseCode = "404", description = "Contrat introuvable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Contrat deja actif ou resilie",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@Parameter(description = "Id du contrat", example = "1") @PathVariable Long id) {
        contratService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
