package com.example.hireflow.dto.applicant;

import java.time.Instant;

/**
 * Public-safe resume metadata DTO (never exposes internal storageKey).
 */
public record ResumeResponse(
        Long id,
        String originalFilename,
        String contentType,
        Long fileSizeBytes,
        boolean isDefault,
        Instant createdAt
) {
}
