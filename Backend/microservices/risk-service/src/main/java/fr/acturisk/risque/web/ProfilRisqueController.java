package fr.acturisk.risque.web;

import fr.acturisk.risque.dto.ProfilRisqueDto;
import fr.acturisk.risque.service.ProfilRisqueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/api/risk-profiles")
@Tag(name = "Profils de risque", description = "Gestion des profils de risque des assurés")
public class ProfilRisqueController {
    private final ProfilRisqueService service;
    private final String port;

    public ProfilRisqueController(ProfilRisqueService service,
                                  @Value("${server.port:8084}") String port) {
        this.service = service;
        this.port = port;
    }

    @GetMapping("/hello")
    @Operation(
            summary = "Vérifier que le microservice est démarré",
            description = "Retourne un message simple indiquant le port de l’instance risk-service qui répond."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Opération réussie")
    })
    public String hello(HttpServletRequest request) {
        String portEffectif = !"0".equals(port) ? port : String.valueOf(request.getLocalPort());
        return "hello I'm risk-service (port " + portEffectif + ")";
    }

    @GetMapping
    @Operation(
            summary = "Lister les profils de risque",
            description = "Retourne l’ensemble des profils de risque enregistrés, triés par identifiant."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Opération réussie")
    })
    public List<ProfilRisqueDto> lister() {
        return service.lister();
    }

    @PostMapping
    @Operation(
            summary = "Créer un profil de risque",
            description = "Crée le profil de risque d’un assuré à partir de son identifiant et de ses informations de santé."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Ressource créée"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "409", description = "Profil de risque déjà existant", content = @Content)
    })
    public ResponseEntity<ProfilRisqueDto> creer(@Valid @RequestBody ProfilRisqueDto.Creation demande) {
        var profil = service.creer(demande);
        var emplacement = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment("{idAssure}").encode().buildAndExpand(profil.idAssure()).toUri();
        return ResponseEntity.created(emplacement).body(profil);
    }

    @GetMapping("/{idAssure}")
    @Operation(
            summary = "Consulter un profil de risque",
            description = "Retourne le profil de risque associé à l’identifiant d’assuré fourni."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Opération réussie"),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    })
    public ProfilRisqueDto consulter(
            @Parameter(description = "Identifiant unique de l’assuré", example = "ASSURE-001")
            @PathVariable String idAssure) {
        return service.consulter(idAssure);
    }

    @PutMapping("/{idAssure}")
    @Operation(
            summary = "Modifier un profil de risque",
            description = "Met à jour les informations de risque d’un assuré existant."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Opération réussie"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    })
    public ProfilRisqueDto modifier(
            @Parameter(description = "Identifiant unique de l’assuré", example = "ASSURE-001")
            @PathVariable String idAssure,
            @Valid @RequestBody ProfilRisqueDto.Modification demande) {
        return service.modifier(idAssure, demande);
    }

    @DeleteMapping("/{idAssure}")
    @Operation(
            summary = "Supprimer un profil de risque",
            description = "Supprime le profil de risque associé à l’identifiant d’assuré fourni."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Ressource supprimée", content = @Content),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    })
    public ResponseEntity<Void> supprimer(
            @Parameter(description = "Identifiant unique de l’assuré", example = "ASSURE-001")
            @PathVariable String idAssure) {
        service.supprimer(idAssure);
        return ResponseEntity.noContent().build();
    }
}
