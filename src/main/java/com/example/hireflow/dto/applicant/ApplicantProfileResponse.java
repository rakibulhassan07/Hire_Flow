package com.example.hireflow.dto.applicant;

import com.example.hireflow.entity.type.AvailabilityStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ApplicantProfileResponse(

        Long id,

        Long userId,

        String firstName,

        String lastName,

        String email,

        String headline,

        String summary,

        LocalDate dateOfBirth,

        String location,

        String profilePictureUrl,

        BigDecimal expectedSalary,

        Integer yearsOfExperience,

        AvailabilityStatus availability,

        String resumeUrl,

        String portfolioUrl,

        String linkedinUrl,

        String githubUrl,

        LocalDateTime createdAt,

        LocalDateTime updatedAt
) {
}