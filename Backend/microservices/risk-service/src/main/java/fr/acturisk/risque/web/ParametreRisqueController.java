package fr.acturisk.risque.web;

import fr.acturisk.risque.dto.ParametreRisqueDto;
import fr.acturisk.risque.service.ParametreRisqueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/api/risk-parameters")
@Tag(name = "Paramètres de risque", description = "Consultation et modification des paramètres de risque")
public class ParametreRisqueController {
    private final ParametreRisqueService service;

    public ParametreRisqueController(ParametreRisqueService service) {
        this.service = service;
    }

    @PreAuthorize("hasRole('ACTUAIRE')")
    @PostMapping
    @Operation(
            summary = "Créer un paramètre de risque",
            description = "Crée un nouveau paramètre de risque identifié par un code facteur unique (rôle ACTUAIRE)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Ressource créée"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ACTUAIRE requis", content = @Content),
            @ApiResponse(responseCode = "409", description = "Facteur de risque déjà existant", content = @Content)
    })
    public ResponseEntity<ParametreRisqueDto> creer(@Valid @RequestBody ParametreRisqueDto.Creation demande) {
        var parametre = service.creer(demande);
        var emplacement = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment("{id}").buildAndExpand(parametre.id()).toUri();
        return ResponseEntity.created(emplacement).body(parametre);
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE', 'ACTUAIRE')")
    @GetMapping
    @Operation(
            summary = "Lister les paramètres de risque",
            description = "Retourne la liste des paramètres de risque enregistrés, triés par identifiant."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Opération réussie")
    })
    public List<ParametreRisqueDto> lister() {
        return service.lister();
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE', 'ACTUAIRE')")
    @GetMapping("/{id}")
    @Operation(
            summary = "Consulter un paramètre de risque",
            description = "Retourne le paramètre de risque correspondant à l’identifiant fourni."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Opération réussie"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    })
    public ParametreRisqueDto consulter(
            @Parameter(description = "Identifiant technique du paramètre de risque", example = "1")
            @PathVariable @Positive Long id) {
        return service.consulter(id);
    }

    @PreAuthorize("hasRole('ACTUAIRE')")
    @PutMapping("/{id}")
    @Operation(
            summary = "Modifier un paramètre de risque",
            description = "Met à jour le poids, le seuil et l’état actif d’un paramètre de risque existant (rôle ACTUAIRE)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Opération réussie"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ACTUAIRE requis", content = @Content),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    })
    public ParametreRisqueDto modifier(
            @Parameter(description = "Identifiant technique du paramètre de risque", example = "1")
            @PathVariable @Positive Long id,
            @Valid @RequestBody ParametreRisqueDto.Modification demande) {
        return service.modifier(id, demande);
    }

    @PreAuthorize("hasRole('ACTUAIRE')")
    @DeleteMapping("/{id}")
    @Operation(
            summary = "Désactiver un paramètre de risque",
            description = "Effectue une suppression logique (actif=false) du paramètre de risque pour préserver l’historique (rôle ACTUAIRE)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Ressource désactivée", content = @Content),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ACTUAIRE requis", content = @Content),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    })
    public ResponseEntity<Void> supprimer(
            @Parameter(description = "Identifiant technique du paramètre de risque", example = "1")
            @PathVariable @Positive Long id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
