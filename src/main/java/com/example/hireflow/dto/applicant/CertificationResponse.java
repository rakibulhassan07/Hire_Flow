package com.example.hireflow.dto.applicant;

import java.time.Instant;
import java.time.LocalDate;

public record CertificationResponse(
        Long id,
        String name,
        String issuingOrganization,
        LocalDate issueDate,
        LocalDate expiryDate,
        String credentialId,
        String credentialUrl,
        Instant createdAt
) {
}
