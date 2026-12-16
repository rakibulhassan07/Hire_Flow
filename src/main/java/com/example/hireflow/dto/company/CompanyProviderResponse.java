package com.example.hireflow.dto.company;

import com.example.hireflow.entity.type.VerificationStatus;

import java.time.Instant;

public record CompanyProviderResponse(
        Long id,
        String name,
        String slug,
        String description,
        String industry,
        String companySize,
        String website,
        String logoUrl,
        String headquarters,
        String contactEmail,
        String contactPhone,
        VerificationStatus verificationStatus,
        Instant verifiedAt,
        String rejectionReason,
        Instant createdAt,
        Instant updatedAt
) {
}
