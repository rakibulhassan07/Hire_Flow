package com.example.hireflow.dto.application;

import com.example.hireflow.entity.type.ApplicationStatus;

import java.time.Instant;
import java.util.List;

/**
 * Applicant-facing application view: never exposes providerInternalNotes.
 */
public record ApplicationApplicantResponse(
        Long id,
        Long jobId,
        String jobTitle,
        String jobSlug,
        String companyName,
        String companySlug,
        Long resumeId,
        String resumeFilenameSnapshot,
        String coverLetter,
        ApplicationStatus status,
        Instant appliedAt,
        Instant updatedAt,
        Instant withdrawnAt,
        List<ApplicationStatusHistoryResponse> history
) {
}
