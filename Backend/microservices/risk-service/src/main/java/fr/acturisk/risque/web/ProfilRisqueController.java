package fr.acturisk.risque.web;

import fr.acturisk.risque.dto.ProfilRisqueDto;
import fr.acturisk.risque.dto.ScoreRisqueDto;
import fr.acturisk.risque.securite.Appelant;
import fr.acturisk.risque.service.ProfilRisqueService;
import fr.acturisk.risque.service.ScoringRisqueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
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
@Tag(name = "Profils de risque", description = "Gestion des profils de risque des assurés et évaluation prédictive")
public class ProfilRisqueController {
    private final ProfilRisqueService service;
    private final ScoringRisqueService scoringService;
    private final String port;

    public ProfilRisqueController(ProfilRisqueService service,
                                  ScoringRisqueService scoringService,
                                  @Value("${server.port:8084}") String port) {
        this.service = service;
        this.scoringService = scoringService;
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

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE', 'ACTUAIRE')")
    @GetMapping
    @Operation(
            summary = "Lister les profils de risque",
            description = "Un assuré ne voit que son propre profil ; un gestionnaire ou un actuaire voit tous les profils."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Opération réussie")
    })
    public List<ProfilRisqueDto> lister(Authentication auth) {
        String impose = Appelant.idAssureImpose(auth);
        return impose != null ? service.listerPourAssure(impose) : service.lister();
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE')")
    @PostMapping
    @Operation(
            summary = "Créer un profil de risque",
            description = "Crée le profil de risque d’un assuré. Un assuré ne peut créer que son propre profil (idAssure = sub, lu dans le jeton s’il est absent)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Ressource créée"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé pour un autre assuré", content = @Content),
            @ApiResponse(responseCode = "409", description = "Profil de risque déjà existant", content = @Content)
    })
    public ResponseEntity<ProfilRisqueDto> creer(@Valid @RequestBody ProfilRisqueDto.Creation demande,
                                                 Authentication auth) {
        String impose = Appelant.idAssureImpose(auth);
        String idAssure = demande.idAssure() != null ? demande.idAssure() : impose;
        if (idAssure == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "idAssure est obligatoire.");
        }
        verifierProprietaireSiAssure(auth, idAssure);
        var profil = service.creer(demande.avecIdAssure(idAssure));
        var emplacement = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment("{idAssure}").encode().buildAndExpand(profil.idAssure()).toUri();
        return ResponseEntity.created(emplacement).body(profil);
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE', 'ACTUAIRE', 'SERVICE')")
    @GetMapping("/{idAssure}")
    @Operation(
            summary = "Consulter un profil de risque",
            description = "Retourne le profil de risque associé à l’identifiant d’assuré fourni."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Opération réussie"),
            @ApiResponse(responseCode = "403", description = "Accès refusé pour un autre assuré", content = @Content),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    })
    public ProfilRisqueDto consulter(
            @Parameter(description = "Identifiant unique de l’assuré", example = "ASSURE-001")
            @PathVariable String idAssure,
            Authentication auth) {
        verifierProprietaireSiAssure(auth, idAssure);
        return service.consulter(idAssure);
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE')")
    @PutMapping("/{idAssure}")
    @Operation(
            summary = "Modifier un profil de risque",
            description = "Met à jour les informations de risque d’un assuré existant (ASSURE sur son propre profil ou GESTIONNAIRE)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Opération réussie"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé", content = @Content),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    })
    public ProfilRisqueDto modifier(
            @Parameter(description = "Identifiant unique de l’assuré", example = "ASSURE-001")
            @PathVariable String idAssure,
            @Valid @RequestBody ProfilRisqueDto.Modification demande,
            Authentication auth) {
        verifierProprietaireSiAssure(auth, idAssure);
        return service.modifier(idAssure, demande);
    }

    @PreAuthorize("hasRole('GESTIONNAIRE')")
    @DeleteMapping("/{idAssure}")
    @Operation(
            summary = "Supprimer un profil de risque",
            description = "Supprime le profil de risque associé à l’identifiant d’assuré fourni (rôle GESTIONNAIRE)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Ressource supprimée", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle GESTIONNAIRE requis", content = @Content),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    })
    public ResponseEntity<Void> supprimer(
            @Parameter(description = "Identifiant unique de l’assuré", example = "ASSURE-001")
            @PathVariable String idAssure) {
        service.supprimer(idAssure);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyRole('ASSURE', 'GESTIONNAIRE', 'ACTUAIRE')")
    @PostMapping("/{idAssure}/score")
    @Operation(
            summary = "Évaluer le score de risque via predictive-scoring",
            description = "Calcule le score de risque et la prime ajustée en appelant predictive-scoring (OpenFeign + Circuit Breaker) à partir du profil et des sinistres approuvés sur les 12 derniers mois."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Score calculé"),
            @ApiResponse(responseCode = "400", description = "Paramètres ou données de scoring invalides", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé pour un autre assuré", content = @Content),
            @ApiResponse(responseCode = "404", description = "Profil introuvable", content = @Content),
            @ApiResponse(responseCode = "502", description = "Réponse invalide de predictive-scoring", content = @Content),
            @ApiResponse(responseCode = "503", description = "Service predictive-scoring indisponible", content = @Content)
    })
    public ScoreRisqueDto evaluerScore(
            @Parameter(description = "Identifiant unique de l’assuré", example = "ASSURE-001")
            @PathVariable String idAssure,
            @Parameter(description = "Prime de base annuelle (valeur de démonstration par défaut : 500.0)", example = "500.0")
            @RequestParam(defaultValue = "500.0") @Positive double basePremium,
            @Parameter(description = "Nombre de maladies chroniques (0 à 10)", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) @Max(10) int chronicDiseases,
            Authentication auth) {
        verifierProprietaireSiAssure(auth, idAssure);
        return scoringService.evaluer(idAssure, basePremium, chronicDiseases);
    }

    private void verifierProprietaireSiAssure(Authentication auth, String idAssure) {
        String impose = Appelant.idAssureImpose(auth);
        if (impose != null && !impose.equals(idAssure)) {
            throw new AccessDeniedException("Ce profil de risque appartient à un autre assuré.");
        }
    }
}
