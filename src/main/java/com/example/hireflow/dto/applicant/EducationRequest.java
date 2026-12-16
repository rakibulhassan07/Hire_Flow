package com.example.hireflow.dto.applicant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record EducationRequest(
        @NotBlank(message = "Institution is required")
        @Size(max = 200)
        String institution,

        @NotBlank(message = "Degree is required")
        @Size(max = 150)
        String degree,

        @Size(max = 150)
        String fieldOfStudy,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        LocalDate endDate,

        Boolean isCurrent,

        @Size(max = 50)
        String grade,

        @Size(max = 5000)
        String description
) {
}
