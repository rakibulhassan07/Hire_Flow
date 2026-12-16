package com.example.hireflow.dto.company;

import com.example.hireflow.entity.type.VerificationStatus;

import java.time.Instant;

public record CompanyVerificationResponse(
        Long id,
        Long companyId,
        VerificationStatus previousStatus,
        VerificationStatus newStatus,
        String notes,
        Instant createdAt,
        Instant reviewedAt
) {
}
