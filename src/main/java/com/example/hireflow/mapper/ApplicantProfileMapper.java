package com.example.hireflow.mapper;

import com.example.hireflow.dto.applicant.*;
import com.example.hireflow.entity.*;
import com.example.hireflow.entity.type.AvailabilityStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ApplicantProfileMapper {

    public ApplicantProfile toEntity(
            ApplicantProfileCreateRequest request,
            User user
    ) {
        return ApplicantProfile.builder()
                .user(user)
                .headline(request.headline())
                .summary(request.summary())
                .dateOfBirth(request.dateOfBirth())
                .location(request.location())
                .profilePictureUrl(request.profilePictureUrl())
                .expectedSalary(request.expectedSalary())
                .yearsOfExperience(request.yearsOfExperience())
                .availability(request.availability() != null
                        ? request.availability()
                        : AvailabilityStatus.IMMEDIATELY_AVAILABLE)
                .resumeUrl(request.resumeUrl())
                .portfolioUrl(request.portfolioUrl())
                .linkedinUrl(request.linkedinUrl())
                .githubUrl(request.githubUrl())
                .build();
    }

    public void updateEntity(
            ApplicantProfile profile,
            ApplicantProfileUpdateRequest request
    ) {
        profile.setHeadline(request.headline());
        profile.setSummary(request.summary());
        profile.setDateOfBirth(request.dateOfBirth());
        profile.setLocation(request.location());
        profile.setProfilePictureUrl(request.profilePictureUrl());
        profile.setExpectedSalary(request.expectedSalary());
        profile.setYearsOfExperience(request.yearsOfExperience());
        if (request.availability() != null) {
            profile.setAvailability(request.availability());
        }
        profile.setResumeUrl(request.resumeUrl());
        profile.setPortfolioUrl(request.portfolioUrl());
        profile.setLinkedinUrl(request.linkedinUrl());
        profile.setGithubUrl(request.githubUrl());
    }

    public ApplicantProfileResponse toResponse(
            ApplicantProfile profile,
            List<EducationResponse> educations,
            List<ExperienceResponse> experiences,
            List<SkillResponse> skills,
            List<CertificationResponse> certifications
    ) {
        User user = profile.getUser();

        return new ApplicantProfileResponse(
                profile.getId(),
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                profile.getHeadline(),
                profile.getSummary(),
                profile.getDateOfBirth(),
                profile.getLocation(),
                profile.getProfilePictureUrl(),
                profile.getExpectedSalary(),
                profile.getYearsOfExperience(),
                profile.getAvailability(),
                profile.getResumeUrl(),
                profile.getPortfolioUrl(),
                profile.getLinkedinUrl(),
                profile.getGithubUrl(),
                profile.getCompletenessScore(),
                educations,
                experiences,
                skills,
                certifications,
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }

    public EducationResponse toEducationResponse(ApplicantEducation edu) {
        return new EducationResponse(
                edu.getId(),
                edu.getInstitution(),
                edu.getDegree(),
                edu.getFieldOfStudy(),
                edu.getStartDate(),
                edu.getEndDate(),
                edu.isCurrent(),
                edu.getGrade(),
                edu.getDescription(),
                edu.getCreatedAt(),
                edu.getUpdatedAt()
        );
    }

    public ExperienceResponse toExperienceResponse(ApplicantExperience exp) {
        return new ExperienceResponse(
                exp.getId(),
                exp.getCompanyName(),
                exp.getJobTitle(),
                exp.getLocation(),
                exp.getEmploymentType(),
                exp.getStartDate(),
                exp.getEndDate(),
                exp.isCurrent(),
                exp.getDescription(),
                exp.getCreatedAt(),
                exp.getUpdatedAt()
        );
    }

    public SkillResponse toSkillResponse(ApplicantSkill skill) {
        return new SkillResponse(
                skill.getId(),
                skill.getSkillName(),
                skill.getProficiencyLevel(),
                skill.getYearsOfExperience(),
                skill.getCreatedAt()
        );
    }

    public CertificationResponse toCertificationResponse(ApplicantCertification cert) {
        return new CertificationResponse(
                cert.getId(),
                cert.getName(),
                cert.getIssuingOrganization(),
                cert.getIssueDate(),
                cert.getExpiryDate(),
                cert.getCredentialId(),
                cert.getCredentialUrl(),
                cert.getCreatedAt()
        );
    }

    public ResumeResponse toResumeResponse(Resume resume) {
        return new ResumeResponse(
                resume.getId(),
                resume.getOriginalFilename(),
                resume.getContentType(),
                resume.getFileSizeBytes(),
                resume.isDefault(),
                resume.getCreatedAt()
        );
    }
}
