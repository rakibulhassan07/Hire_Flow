package com.example.hireflow.dto.job;

import com.example.hireflow.entity.type.EmploymentType;
import com.example.hireflow.entity.type.JobStatus;
import com.example.hireflow.entity.type.WorkplaceType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record JobProviderResponse(
        Long id,
        Long companyId,
        String companyName,
        String companySlug,
        Long categoryId,
        String categoryName,
        String title,
        String slug,
        String description,
        String responsibilities,
        String requirements,
        String qualifications,
        EmploymentType employmentType,
        WorkplaceType workplaceType,
        Integer minExperienceYears,
        Integer maxExperienceYears,
        BigDecimal salaryMin,
        BigDecimal salaryMax,
        String salaryCurrency,
        boolean salaryVisible,
        String location,
        Integer vacancies,
        Instant applicationDeadline,
        JobStatus status,
        String moderationNote,
        Instant publishedAt,
        List<String> skills,
        Instant createdAt,
        Instant updatedAt
) {
}
