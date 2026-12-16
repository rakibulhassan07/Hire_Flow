package com.example.hireflow.dto.job;

import com.example.hireflow.entity.type.EmploymentType;
import com.example.hireflow.entity.type.WorkplaceType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record JobCreateRequest(

        @NotBlank(message = "Job title is required")
        @Size(max = 200)
        String title,

        Long categoryId,

        @NotBlank(message = "Job description is required")
        @Size(max = 20000)
        String description,

        @Size(max = 10000)
        String responsibilities,

        @Size(max = 10000)
        String requirements,

        @Size(max = 10000)
        String qualifications,

        @NotNull(message = "Employment type is required")
        EmploymentType employmentType,

        @NotNull(message = "Workplace type is required")
        WorkplaceType workplaceType,

        @Min(0)
        Integer minExperienceYears,

        @Min(0)
        Integer maxExperienceYears,

        @DecimalMin(value = "0.0", inclusive = true)
        BigDecimal salaryMin,

        @DecimalMin(value = "0.0", inclusive = true)
        BigDecimal salaryMax,

        @Size(max = 10)
        String salaryCurrency,

        Boolean salaryVisible,

        @NotBlank(message = "Location is required")
        @Size(max = 200)
        String location,

        @Min(1)
        Integer vacancies,

        Instant applicationDeadline,

        List<@NotBlank @Size(max = 100) String> skills
) {
}
