package com.example.hireflow.dto.application;

import com.example.hireflow.entity.type.ApplicationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ApplicationProviderResponse(
        Long id,
        Long jobId,
        String jobTitle,
        Long applicantUserId,
        String applicantName,
        String applicantEmail,
        String applicantHeadline,
        String applicantLocation,
        Integer yearsOfExperience,
        BigDecimal expectedSalary,
        Long resumeId,
        String resumeDownloadUrl,
        String resumeFilenameSnapshot,
        String coverLetter,
        String screeningAnswersJson,
        ApplicationStatus status,
        String providerInternalNotes,
        Instant appliedAt,
        Instant updatedAt,
        Instant withdrawnAt,
        List<ApplicationStatusHistoryResponse> history
) {
}
