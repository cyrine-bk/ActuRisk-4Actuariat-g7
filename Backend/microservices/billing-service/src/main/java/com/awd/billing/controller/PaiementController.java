package com.awd.billing.controller;

import com.awd.billing.dto.PaiementResponse;
import com.awd.billing.entity.SensPaiement;
import com.awd.billing.service.PaiementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/paiements")
@Tag(name = "Paiements")
public class PaiementController {

    private final PaiementService service;

    public PaiementController(PaiementService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "Lister les paiements (filtres optionnels)")
    public List<PaiementResponse> list(@RequestParam(required = false) String idAssure,
                                       @RequestParam(required = false) SensPaiement sens) {
        return service.list(idAssure, sens);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detail d'un paiement")
    public PaiementResponse get(@PathVariable Long id) { return service.get(id); }
}
