package com.example.hireflow.controller;

import com.example.hireflow.dto.applicant.*;
import com.example.hireflow.security.CustomUserDetails;
import com.example.hireflow.service.ApplicantService;
import com.example.hireflow.service.ResumeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/applicants")
@RequiredArgsConstructor
@PreAuthorize("hasRole('APPLICANT')")
public class ApplicantController {

    private final ApplicantService applicantService;
    private final ResumeService resumeService;

    @PostMapping("/me/profile")
    public ResponseEntity<ApplicantProfileResponse> createProfile(
            Authentication authentication,
            @Valid @RequestBody ApplicantProfileCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicantService.createProfile(getUserId(authentication), request));
    }

    @GetMapping("/me/profile")
    public ResponseEntity<ApplicantProfileResponse> getMyProfile(Authentication authentication) {
        return ResponseEntity.ok(applicantService.getMyProfile(getUserId(authentication)));
    }

    @PutMapping("/me/profile")
    public ResponseEntity<ApplicantProfileResponse> updateProfile(
            Authentication authentication,
            @Valid @RequestBody ApplicantProfileUpdateRequest request
    ) {
        return ResponseEntity.ok(applicantService.updateProfile(getUserId(authentication), request));
    }

    @DeleteMapping("/me/profile")
    public ResponseEntity<Void> deleteProfile(Authentication authentication) {
        applicantService.deleteProfile(getUserId(authentication));
        return ResponseEntity.noContent().build();
    }

    // --- Structured profile sections ---

    @PostMapping("/me/profile/educations")
    public ResponseEntity<EducationResponse> addEducation(
            Authentication authentication,
            @Valid @RequestBody EducationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicantService.addEducation(getUserId(authentication), request));
    }

    @PutMapping("/me/profile/educations/{educationId}")
    public ResponseEntity<EducationResponse> updateEducation(
            Authentication authentication,
            @PathVariable Long educationId,
            @Valid @RequestBody EducationRequest request
    ) {
        return ResponseEntity.ok(applicantService.updateEducation(getUserId(authentication), educationId, request));
    }

    @DeleteMapping("/me/profile/educations/{educationId}")
    public ResponseEntity<Void> deleteEducation(
            Authentication authentication,
            @PathVariable Long educationId
    ) {
        applicantService.deleteEducation(getUserId(authentication), educationId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/me/profile/experiences")
    public ResponseEntity<ExperienceResponse> addExperience(
            Authentication authentication,
            @Valid @RequestBody ExperienceRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicantService.addExperience(getUserId(authentication), request));
    }

    @PutMapping("/me/profile/experiences/{experienceId}")
    public ResponseEntity<ExperienceResponse> updateExperience(
            Authentication authentication,
            @PathVariable Long experienceId,
            @Valid @RequestBody ExperienceRequest request
    ) {
        return ResponseEntity.ok(applicantService.updateExperience(getUserId(authentication), experienceId, request));
    }

    @DeleteMapping("/me/profile/experiences/{experienceId}")
    public ResponseEntity<Void> deleteExperience(
            Authentication authentication,
            @PathVariable Long experienceId
    ) {
        applicantService.deleteExperience(getUserId(authentication), experienceId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/me/profile/skills")
    public ResponseEntity<SkillResponse> addSkill(
            Authentication authentication,
            @Valid @RequestBody SkillRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicantService.addSkill(getUserId(authentication), request));
    }

    @DeleteMapping("/me/profile/skills/{skillId}")
    public ResponseEntity<Void> deleteSkill(
            Authentication authentication,
            @PathVariable Long skillId
    ) {
        applicantService.deleteSkill(getUserId(authentication), skillId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/me/profile/certifications")
    public ResponseEntity<CertificationResponse> addCertification(
            Authentication authentication,
            @Valid @RequestBody CertificationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicantService.addCertification(getUserId(authentication), request));
    }

    @DeleteMapping("/me/profile/certifications/{certificationId}")
    public ResponseEntity<Void> deleteCertification(
            Authentication authentication,
            @PathVariable Long certificationId
    ) {
        applicantService.deleteCertification(getUserId(authentication), certificationId);
        return ResponseEntity.noContent().build();
    }

    // --- Resume management ---

    @GetMapping("/me/resumes")
    public ResponseEntity<List<ResumeResponse>> listMyResumes(Authentication authentication) {
        return ResponseEntity.ok(resumeService.listMyResumes(getUserId(authentication)));
    }

    @PostMapping(value = "/me/resumes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResumeResponse> uploadResume(
            Authentication authentication,
            @RequestPart("file") MultipartFile file,
            @RequestParam(name = "isDefault", defaultValue = "false") boolean isDefault
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(resumeService.uploadResume(getUserId(authentication), file, isDefault));
    }

    @PatchMapping("/me/resumes/{resumeId}/default")
    public ResponseEntity<ResumeResponse> setDefaultResume(
            Authentication authentication,
            @PathVariable Long resumeId
    ) {
        return ResponseEntity.ok(resumeService.setDefaultResume(getUserId(authentication), resumeId));
    }

    @DeleteMapping("/me/resumes/{resumeId}")
    public ResponseEntity<Void> deleteResume(
            Authentication authentication,
            @PathVariable Long resumeId
    ) {
        resumeService.deleteResume(getUserId(authentication), resumeId);
        return ResponseEntity.noContent().build();
    }

    private Long getUserId(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return userDetails.getUserId();
    }
}
