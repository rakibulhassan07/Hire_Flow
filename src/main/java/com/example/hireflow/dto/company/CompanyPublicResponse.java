package com.example.hireflow.dto.company;

import com.example.hireflow.entity.type.VerificationStatus;

import java.time.Instant;

/**
 * Public-safe company representation (never exposes ownerUserId, logoStorageKey, or private rejection reasons).
 */
public record CompanyPublicResponse(
        Long id,
        String name,
        String slug,
        String description,
        String industry,
        String companySize,
        String website,
        String logoUrl,
        String headquarters,
        VerificationStatus verificationStatus,
        boolean verified,
        Instant verifiedAt,
        Instant createdAt
) {
}
