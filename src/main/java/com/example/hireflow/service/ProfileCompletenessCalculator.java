package com.example.hireflow.service;

import com.example.hireflow.entity.ApplicantProfile;
import com.example.hireflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Deterministic 0-100 profile completeness scorer backed by live profile and child counts.
 */
@Component
@RequiredArgsConstructor
public class ProfileCompletenessCalculator {

    private final ApplicantEducationRepository educationRepository;
    private final ApplicantExperienceRepository experienceRepository;
    private final ApplicantSkillRepository skillRepository;
    private final ResumeRepository resumeRepository;

    public int calculateAndUpdate(ApplicantProfile profile) {
        int score = 0;

        if (hasText(profile.getHeadline())) {
            score += 15;
        }
        if (profile.getSummary() != null && profile.getSummary().trim().length() >= 30) {
            score += 15;
        }
        if (hasText(profile.getLocation())) {
            score += 10;
        }
        if (profile.getAvailability() != null
                && (profile.getExpectedSalary() != null || profile.getYearsOfExperience() != null)) {
            score += 10;
        }
        if (hasText(profile.getPortfolioUrl())
                || hasText(profile.getLinkedinUrl())
                || hasText(profile.getGithubUrl())) {
            score += 10;
        }
        if (educationRepository.countByProfileId(profile.getId()) > 0) {
            score += 15;
        }
        if (experienceRepository.countByProfileId(profile.getId()) > 0) {
            score += 10;
        }
        if (skillRepository.countByProfileId(profile.getId()) > 0) {
            score += 10;
        }
        boolean hasResume = resumeRepository.countByUserIdAndDeletedAtIsNull(profile.getUser().getId()) > 0
                || hasText(profile.getResumeUrl());
        if (hasResume) {
            score += 5;
        }

        profile.setCompletenessScore(score);
        return score;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
