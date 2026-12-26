package com.awd.policy.controller;

import com.awd.policy.dto.FormuleRequest;
import com.awd.policy.dto.FormuleResponse;
import com.awd.policy.service.FormuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/formules")
@Tag(name = "Formules", description = "Gestion des formules d'assurance et de leurs garanties")
public class FormuleController {

    private final FormuleService formuleService;

    public FormuleController(FormuleService formuleService) {
        this.formuleService = formuleService;
    }

    @GetMapping
    @Operation(summary = "Lister toutes les formules")
    @ApiResponse(responseCode = "200", description = "Liste des formules")
    public List<FormuleResponse> findAll() {
        return formuleService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une formule par son id")
    @ApiResponse(responseCode = "200", description = "Formule trouvee")
    @ApiResponse(responseCode = "404", description = "Formule introuvable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public FormuleResponse findById(@Parameter(description = "Id de la formule", example = "1") @PathVariable Long id) {
        return formuleService.findById(id);
    }

    @PreAuthorize("hasRole('ACTUAIRE')")
    @PostMapping
    @Operation(summary = "Creer une formule avec ses garanties")
    @ApiResponse(responseCode = "201", description = "Formule creee")
    @ApiResponse(responseCode = "400", description = "Donnees invalides",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Nom de formule deja utilise",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<FormuleResponse> create(@Valid @RequestBody FormuleRequest request) {
        FormuleResponse created = formuleService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PreAuthorize("hasRole('ACTUAIRE')")
    @PutMapping("/{id}")
    @Operation(summary = "Modifier une formule", description = "Les garanties envoyees remplacent les anciennes.")
    @ApiResponse(responseCode = "200", description = "Formule modifiee")
    @ApiResponse(responseCode = "400", description = "Donnees invalides",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Formule introuvable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Nom de formule deja utilise",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public FormuleResponse update(@Parameter(description = "Id de la formule", example = "1") @PathVariable Long id,
                                  @Valid @RequestBody FormuleRequest request) {
        return formuleService.update(id, request);
    }

    @PreAuthorize("hasRole('ACTUAIRE')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une formule", description = "Refuse (409) si des contrats utilisent cette formule.")
    @ApiResponse(responseCode = "204", description = "Formule supprimee")
    @ApiResponse(responseCode = "404", description = "Formule introuvable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Formule utilisee par des contrats",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@Parameter(description = "Id de la formule", example = "1") @PathVariable Long id) {
        formuleService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
