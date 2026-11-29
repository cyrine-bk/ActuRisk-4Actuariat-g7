package com.awd.billing.dto;

import com.awd.billing.entity.MoyenPaiement;
import jakarta.validation.constraints.NotNull;

/** simulerRefus : permet de tester le code 402 sans vraie passerelle de paiement. */
public record PaiementRequest(@NotNull MoyenPaiement moyen, Boolean simulerRefus) {}
