package fr.acturisk.risque.web;

import fr.acturisk.risque.dto.ProfilRisqueDto;
import fr.acturisk.risque.securite.Appelant;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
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

    @PreAuthorize("hasRole('ACTUAIRE')")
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

    @PreAuthorize("hasRole('ASSURE')")
    @PostMapping
    @Operation(
            summary = "Créer un profil de risque",
            description = "Crée le profil de risque d’un assuré à partir de ses informations de santé. L’identifiant de l’assuré est lu dans le jeton."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Ressource créée"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "409", description = "Profil de risque déjà existant", content = @Content)
    })
    public ResponseEntity<ProfilRisqueDto> creer(@Valid @RequestBody ProfilRisqueDto.Creation demande,
                                                 Authentication auth) {
        String impose = Appelant.idAssureImpose(auth);
        if (impose == null && demande.idAssure() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "idAssure est obligatoire.");
        }
        var profil = service.creer(impose != null ? demande.avecIdAssure(impose) : demande);
        var emplacement = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment("{idAssure}").encode().buildAndExpand(profil.idAssure()).toUri();
        return ResponseEntity.created(emplacement).body(profil);
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'ACTUAIRE', 'SERVICE')")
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
            @PathVariable String idAssure, Authentication auth) {
        verifierProprietaire(idAssure, auth);
        return service.consulter(idAssure);
    }

    @PreAuthorize("hasRole('ASSURE')")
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
            @Valid @RequestBody ProfilRisqueDto.Modification demande,
            Authentication auth) {
        verifierProprietaire(idAssure, auth);
        return service.modifier(idAssure, demande);
    }

    @PreAuthorize("hasRole('ASSURE')")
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
            @PathVariable String idAssure, Authentication auth) {
        verifierProprietaire(idAssure, auth);
        service.supprimer(idAssure);
        return ResponseEntity.noContent().build();
    }

    /** Données de santé : un assuré n’accède qu’à son propre profil. */
    private void verifierProprietaire(String idAssure, Authentication auth) {
        String impose = Appelant.idAssureImpose(auth);
        if (impose != null && !impose.equals(idAssure)) {
            throw new AccessDeniedException("Ce profil appartient à un autre assuré");
        }
    }
}
