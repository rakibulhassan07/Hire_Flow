package com.example.hireflow.service;

import com.example.hireflow.dto.applicant.*;
import com.example.hireflow.entity.*;
import com.example.hireflow.entity.type.AvailabilityStatus;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.exception.BadRequestException;
import com.example.hireflow.exception.DuplicateResourceException;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.mapper.ApplicantProfileMapper;
import com.example.hireflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ApplicantService {

    private final ApplicantProfileRepository applicantProfileRepository;
    private final ApplicantEducationRepository educationRepository;
    private final ApplicantExperienceRepository experienceRepository;
    private final ApplicantSkillRepository skillRepository;
    private final ApplicantCertificationRepository certificationRepository;
    private final UserRepository userRepository;
    private final ApplicantProfileMapper applicantProfileMapper;
    private final ProfileCompletenessCalculator completenessCalculator;

    public ApplicantProfileResponse createProfile(
            Long userId,
            ApplicantProfileCreateRequest request
    ) {
        User user = getApplicantUser(userId);

        ApplicantProfile existing = applicantProfileRepository.findByUserId(userId).orElse(null);
        if (existing != null && existing.getDeletedAt() == null) {
            throw new BadRequestException("Applicant profile already exists");
        }

        ApplicantProfile profile;
        if (existing != null) {
            // Reactivate soft-deleted profile cleanly without violating uk_applicant_profiles_user_id
            existing.setDeletedAt(null);
            existing.setHeadline(request.headline());
            existing.setSummary(request.summary());
            existing.setDateOfBirth(request.dateOfBirth());
            existing.setLocation(request.location());
            existing.setProfilePictureUrl(request.profilePictureUrl());
            existing.setExpectedSalary(request.expectedSalary());
            existing.setYearsOfExperience(request.yearsOfExperience());
            existing.setAvailability(request.availability() != null
                    ? request.availability()
                    : AvailabilityStatus.IMMEDIATELY_AVAILABLE);
            existing.setResumeUrl(request.resumeUrl());
            existing.setPortfolioUrl(request.portfolioUrl());
            existing.setLinkedinUrl(request.linkedinUrl());
            existing.setGithubUrl(request.githubUrl());
            profile = applicantProfileRepository.save(existing);
        } else {
            profile = applicantProfileMapper.toEntity(request, user);
            profile = applicantProfileRepository.save(profile);
        }

        completenessCalculator.calculateAndUpdate(profile);
        profile = applicantProfileRepository.save(profile);
        return buildFullProfileResponse(profile);
    }

    @Transactional(readOnly = true)
    public ApplicantProfileResponse getMyProfile(Long userId) {
        ApplicantProfile profile = getActiveProfile(userId);
        return buildFullProfileResponse(profile);
    }

    public ApplicantProfileResponse updateProfile(
            Long userId,
            ApplicantProfileUpdateRequest request
    ) {
        ApplicantProfile profile = getActiveProfile(userId);
        applicantProfileMapper.updateEntity(profile, request);
        completenessCalculator.calculateAndUpdate(profile);
        ApplicantProfile updatedProfile = applicantProfileRepository.save(profile);
        return buildFullProfileResponse(updatedProfile);
    }

    public void deleteProfile(Long userId) {
        ApplicantProfile profile = getActiveProfile(userId);
        profile.setDeletedAt(Instant.now());
        applicantProfileRepository.save(profile);
    }

    // --- Education ---

    public EducationResponse addEducation(Long userId, EducationRequest request) {
        boolean current = Boolean.TRUE.equals(request.isCurrent());
        validateDateOrder(request.startDate(), request.endDate(), current, "Education end date must be on or after start date");
        ApplicantProfile profile = getActiveProfile(userId);

        ApplicantEducation education = ApplicantEducation.builder()
                .profile(profile)
                .institution(request.institution().trim())
                .degree(request.degree().trim())
                .fieldOfStudy(trimOrNull(request.fieldOfStudy()))
                .startDate(request.startDate())
                .endDate(current ? null : request.endDate())
                .isCurrent(current)
                .grade(trimOrNull(request.grade()))
                .description(trimOrNull(request.description()))
                .build();

        ApplicantEducation saved = educationRepository.save(education);
        recalculateAndSave(profile);
        return applicantProfileMapper.toEducationResponse(saved);
    }

    public EducationResponse updateEducation(Long userId, Long educationId, EducationRequest request) {
        boolean current = Boolean.TRUE.equals(request.isCurrent());
        validateDateOrder(request.startDate(), request.endDate(), current, "Education end date must be on or after start date");
        ApplicantProfile profile = getActiveProfile(userId);
        ApplicantEducation education = educationRepository.findByIdAndProfileUserId(educationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Education entry not found"));

        education.setInstitution(request.institution().trim());
        education.setDegree(request.degree().trim());
        education.setFieldOfStudy(trimOrNull(request.fieldOfStudy()));
        education.setStartDate(request.startDate());
        education.setCurrent(current);
        education.setEndDate(current ? null : request.endDate());
        education.setGrade(trimOrNull(request.grade()));
        education.setDescription(trimOrNull(request.description()));

        ApplicantEducation updated = educationRepository.save(education);
        recalculateAndSave(profile);
        return applicantProfileMapper.toEducationResponse(updated);
    }

    public void deleteEducation(Long userId, Long educationId) {
        ApplicantProfile profile = getActiveProfile(userId);
        ApplicantEducation education = educationRepository.findByIdAndProfileUserId(educationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Education entry not found"));
        educationRepository.delete(education);
        recalculateAndSave(profile);
    }

    // --- Experience ---

    public ExperienceResponse addExperience(Long userId, ExperienceRequest request) {
        boolean current = Boolean.TRUE.equals(request.isCurrent());
        validateDateOrder(request.startDate(), request.endDate(), current, "Experience end date must be on or after start date");
        ApplicantProfile profile = getActiveProfile(userId);

        ApplicantExperience experience = ApplicantExperience.builder()
                .profile(profile)
                .companyName(request.companyName().trim())
                .jobTitle(request.jobTitle().trim())
                .location(trimOrNull(request.location()))
                .employmentType(trimOrNull(request.employmentType()))
                .startDate(request.startDate())
                .endDate(current ? null : request.endDate())
                .isCurrent(current)
                .description(trimOrNull(request.description()))
                .build();

        ApplicantExperience saved = experienceRepository.save(experience);
        recalculateAndSave(profile);
        return applicantProfileMapper.toExperienceResponse(saved);
    }

    public ExperienceResponse updateExperience(Long userId, Long experienceId, ExperienceRequest request) {
        boolean current = Boolean.TRUE.equals(request.isCurrent());
        validateDateOrder(request.startDate(), request.endDate(), current, "Experience end date must be on or after start date");
        ApplicantProfile profile = getActiveProfile(userId);
        ApplicantExperience experience = experienceRepository.findByIdAndProfileUserId(experienceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Experience entry not found"));

        experience.setCompanyName(request.companyName().trim());
        experience.setJobTitle(request.jobTitle().trim());
        experience.setLocation(trimOrNull(request.location()));
        experience.setEmploymentType(trimOrNull(request.employmentType()));
        experience.setStartDate(request.startDate());
        experience.setCurrent(current);
        experience.setEndDate(current ? null : request.endDate());
        experience.setDescription(trimOrNull(request.description()));

        ApplicantExperience updated = experienceRepository.save(experience);
        recalculateAndSave(profile);
        return applicantProfileMapper.toExperienceResponse(updated);
    }

    public void deleteExperience(Long userId, Long experienceId) {
        ApplicantProfile profile = getActiveProfile(userId);
        ApplicantExperience experience = experienceRepository.findByIdAndProfileUserId(experienceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Experience entry not found"));
        experienceRepository.delete(experience);
        recalculateAndSave(profile);
    }

    // --- Skills ---

    public SkillResponse addSkill(Long userId, SkillRequest request) {
        ApplicantProfile profile = getActiveProfile(userId);
        String skillName = request.skillName().trim();

        if (skillRepository.existsByProfileIdAndSkillNameIgnoreCase(profile.getId(), skillName)) {
            throw new DuplicateResourceException("Skill already added: " + skillName);
        }

        ApplicantSkill skill = ApplicantSkill.builder()
                .profile(profile)
                .skillName(skillName)
                .proficiencyLevel(request.proficiencyLevel())
                .yearsOfExperience(request.yearsOfExperience())
                .build();

        ApplicantSkill saved = skillRepository.save(skill);
        recalculateAndSave(profile);
        return applicantProfileMapper.toSkillResponse(saved);
    }

    public void deleteSkill(Long userId, Long skillId) {
        ApplicantProfile profile = getActiveProfile(userId);
        ApplicantSkill skill = skillRepository.findByIdAndProfileUserId(skillId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill entry not found"));
        skillRepository.delete(skill);
        recalculateAndSave(profile);
    }

    // --- Certifications ---

    public CertificationResponse addCertification(Long userId, CertificationRequest request) {
        validateDateOrder(request.issueDate(), request.expiryDate(), false, "Certification expiry date must be on or after issue date");
        ApplicantProfile profile = getActiveProfile(userId);

        ApplicantCertification certification = ApplicantCertification.builder()
                .profile(profile)
                .name(request.name().trim())
                .issuingOrganization(request.issuingOrganization().trim())
                .issueDate(request.issueDate())
                .expiryDate(request.expiryDate())
                .credentialId(trimOrNull(request.credentialId()))
                .credentialUrl(trimOrNull(request.credentialUrl()))
                .build();

        ApplicantCertification saved = certificationRepository.save(certification);
        return applicantProfileMapper.toCertificationResponse(saved);
    }

    public void deleteCertification(Long userId, Long certificationId) {
        getActiveProfile(userId);
        ApplicantCertification certification = certificationRepository.findByIdAndProfileUserId(certificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Certification entry not found"));
        certificationRepository.delete(certification);
    }

    // --- Helpers ---

    private ApplicantProfile getActiveProfile(Long userId) {
        return applicantProfileRepository.findByUserIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Applicant profile not found"));
    }

    private User getApplicantUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() != RoleType.APPLICANT) {
            throw new BadRequestException("Only applicants can have an applicant profile");
        }
        return user;
    }

    private void recalculateAndSave(ApplicantProfile profile) {
        completenessCalculator.calculateAndUpdate(profile);
        applicantProfileRepository.save(profile);
    }

    private ApplicantProfileResponse buildFullProfileResponse(ApplicantProfile profile) {
        Long profileId = profile.getId();
        List<EducationResponse> educations = educationRepository.findAllByProfileIdOrderByStartDateDesc(profileId)
                .stream().map(applicantProfileMapper::toEducationResponse).toList();
        List<ExperienceResponse> experiences = experienceRepository.findAllByProfileIdOrderByStartDateDesc(profileId)
                .stream().map(applicantProfileMapper::toExperienceResponse).toList();
        List<SkillResponse> skills = skillRepository.findAllByProfileIdOrderBySkillNameAsc(profileId)
                .stream().map(applicantProfileMapper::toSkillResponse).toList();
        List<CertificationResponse> certifications = certificationRepository.findAllByProfileIdOrderByIssueDateDesc(profileId)
                .stream().map(applicantProfileMapper::toCertificationResponse).toList();

        return applicantProfileMapper.toResponse(profile, educations, experiences, skills, certifications);
    }

    private void validateDateOrder(LocalDate start, LocalDate end, boolean isCurrent, String message) {
        if (!isCurrent && start != null && end != null && end.isBefore(start)) {
            throw new BadRequestException(message);
        }
    }

    private String trimOrNull(String value) {
        return value != null && !value.isBlank() ? value.trim() : null;
    }
}
