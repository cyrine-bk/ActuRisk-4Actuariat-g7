package com.awd.claim.dto;

import java.util.List;

/** Vue de la formule utile a claim-service (memes cles que le JSON de policy-service). */
public record FormuleDto(Long id, String nom, List<GarantieDto> garanties) {
}
