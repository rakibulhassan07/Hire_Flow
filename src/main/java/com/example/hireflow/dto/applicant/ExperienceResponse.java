package com.example.hireflow.dto.applicant;

import java.time.Instant;
import java.time.LocalDate;

public record ExperienceResponse(
        Long id,
        String companyName,
        String jobTitle,
        String location,
        String employmentType,
        LocalDate startDate,
        LocalDate endDate,
        boolean isCurrent,
        String description,
        Instant createdAt,
        Instant updatedAt
) {
}
