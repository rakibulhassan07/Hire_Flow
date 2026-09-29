package com.example.hireflow.dto.applicant;

import com.example.hireflow.entity.type.AvailabilityStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ApplicantProfileCreateRequest(

        @Size(max = 150)
        String headline,

        @Size(max = 5000)
        String summary,

        LocalDate dateOfBirth,

        @Size(max = 150)
        String location,

        @Size(max = 500)
        String profilePictureUrl,

        @DecimalMin(
                value = "0.0",
                inclusive = true
        )
        BigDecimal expectedSalary,

        @Min(0)
        Integer yearsOfExperience,

        AvailabilityStatus availability,

        @Size(max = 500)
        String resumeUrl,

        @Size(max = 500)
        String portfolioUrl,

        @Size(max = 500)
        String linkedinUrl,

        @Size(max = 500)
        String githubUrl
) {
}