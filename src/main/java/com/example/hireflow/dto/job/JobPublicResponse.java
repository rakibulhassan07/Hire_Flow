package com.example.hireflow.dto.job;

import com.example.hireflow.entity.type.EmploymentType;
import com.example.hireflow.entity.type.WorkplaceType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Public-safe job view: omits internal moderation notes and hides salary fields when salaryVisible is false.
 */
public record JobPublicResponse(
        Long id,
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
        Instant publishedAt,
        String categoryName,
        String categorySlug,
        String companyName,
        String companySlug,
        boolean companyVerified,
        List<String> skills
) {
}
