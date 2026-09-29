package com.example.hireflow.mapper;

import com.example.hireflow.dto.applicant.ApplicantProfileCreateRequest;
import com.example.hireflow.dto.applicant.ApplicantProfileResponse;
import com.example.hireflow.dto.applicant.ApplicantProfileUpdateRequest;
import com.example.hireflow.entity.ApplicantProfile;
import com.example.hireflow.entity.User;
import org.springframework.stereotype.Component;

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
                .availability(request.availability())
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
        profile.setAvailability(request.availability());
        profile.setResumeUrl(request.resumeUrl());
        profile.setPortfolioUrl(request.portfolioUrl());
        profile.setLinkedinUrl(request.linkedinUrl());
        profile.setGithubUrl(request.githubUrl());
    }

    public ApplicantProfileResponse toResponse(
            ApplicantProfile profile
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
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}