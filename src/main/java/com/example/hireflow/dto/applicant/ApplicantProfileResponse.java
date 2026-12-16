package com.example.hireflow.dto.applicant;

import com.example.hireflow.entity.type.AvailabilityStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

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

        Integer completenessScore,

        List<EducationResponse> educations,

        List<ExperienceResponse> experiences,

        List<SkillResponse> skills,

        List<CertificationResponse> certifications,

        LocalDateTime createdAt,

        LocalDateTime updatedAt
) {
}
