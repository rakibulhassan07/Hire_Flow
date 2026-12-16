package com.example.hireflow.dto.applicant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ExperienceRequest(
        @NotBlank(message = "Company name is required")
        @Size(max = 200)
        String companyName,

        @NotBlank(message = "Job title is required")
        @Size(max = 150)
        String jobTitle,

        @Size(max = 150)
        String location,

        @Size(max = 50)
        String employmentType,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        LocalDate endDate,

        Boolean isCurrent,

        @Size(max = 5000)
        String description
) {
}
