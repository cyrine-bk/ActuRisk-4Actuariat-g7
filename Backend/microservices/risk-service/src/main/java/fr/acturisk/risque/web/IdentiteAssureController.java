package fr.acturisk.risque.web;

import fr.acturisk.risque.modele.IdentiteAssure;
import fr.acturisk.risque.repository.IdentiteAssureRepository;
import fr.acturisk.risque.securite.Appelant;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/risk-profiles/identities")
public class IdentiteAssureController {
    private final IdentiteAssureRepository identites;

    public IdentiteAssureController(IdentiteAssureRepository identites) {
        this.identites = identites;
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('ASSURE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Actualiser mon identité à partir du jeton Keycloak validé")
    public void actualiser(@AuthenticationPrincipal Jwt jwt) {
        // Aucun identifiant ni nom fourni par le navigateur n'est accepté.
        identites.save(new IdentiteAssure(jwt.getSubject(), jwt.getClaimAsString("given_name"),
                jwt.getClaimAsString("family_name"), jwt.getClaimAsString("preferred_username")));
    }

    @GetMapping("/insured")
    @PreAuthorize("hasAnyRole('GESTIONNAIRE', 'ACTUAIRE')")
    @Operation(summary = "Identifier les assurés accessibles pour la gestion ou l'évaluation")
    public ResponseEntity<List<IdentiteAssure>> lister(Authentication auth) {
        // Le gestionnaire peut créer un dossier pour un assuré sans profil.
        var visibles = Appelant.estGestionnaire(auth) ? identites.findAll() : identites.avecProfil();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(visibles);
    }
}
