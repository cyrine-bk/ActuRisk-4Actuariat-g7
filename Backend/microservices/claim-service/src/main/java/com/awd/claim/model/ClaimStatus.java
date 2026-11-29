package com.awd.claim.model;

/**
 * Cycle de vie d'un sinistre.
 * DECLARED -> UNDER_REVIEW -> APPROVED / REJECTED -> PAID
 */
public enum ClaimStatus {
    DECLARED,
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    PAID
}
