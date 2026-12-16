package com.example.hireflow.dto.applicant;

import java.time.Instant;
import java.time.LocalDate;

public record EducationResponse(
        Long id,
        String institution,
        String degree,
        String fieldOfStudy,
        LocalDate startDate,
        LocalDate endDate,
        boolean isCurrent,
        String grade,
        String description,
        Instant createdAt,
        Instant updatedAt
) {
}
