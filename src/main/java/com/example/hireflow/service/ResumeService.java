package com.example.hireflow.service;

import com.example.hireflow.dto.applicant.ResumeResponse;
import com.example.hireflow.entity.Resume;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.exception.BadRequestException;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.mapper.ApplicantProfileMapper;
import com.example.hireflow.repository.ApplicantProfileRepository;
import com.example.hireflow.repository.ResumeRepository;
import com.example.hireflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ResumeService {

    private static final int MAX_RESUMES_PER_APPLICANT = 5;

    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;
    private final ApplicantProfileRepository applicantProfileRepository;
    private final ProfileCompletenessCalculator completenessCalculator;
    private final FileStorageService fileStorageService;
    private final ApplicantProfileMapper mapper;
    private final List<ResumeAccessPolicy> accessPolicies;

    @Transactional(readOnly = true)
    public List<ResumeResponse> listMyResumes(Long userId) {
        return resumeRepository.findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId)
                .stream()
                .map(mapper::toResumeResponse)
                .toList();
    }

    public ResumeResponse uploadResume(Long userId, MultipartFile file, boolean makeDefault) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() != RoleType.APPLICANT) {
            throw new BadRequestException("Only applicants can upload resumes");
        }

        List<Resume> existing = resumeRepository.findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId);
        if (existing.size() >= MAX_RESUMES_PER_APPLICANT) {
            throw new BadRequestException("Maximum number of active resumes (" + MAX_RESUMES_PER_APPLICANT + ") reached");
        }

        FileStorageService.StoredFile stored = fileStorageService.storeResume(file);

        boolean setAsDefault = makeDefault || existing.isEmpty();
        if (setAsDefault) {
            for (Resume item : existing) {
                if (item.isDefault()) {
                    item.setDefault(false);
                    resumeRepository.save(item);
                }
            }
        }

        Resume resume = Resume.builder()
                .user(user)
                .originalFilename(stored.sanitizedFilename())
                .storageKey(stored.storageKey())
                .contentType(stored.contentType())
                .fileSizeBytes(stored.sizeBytes())
                .isDefault(setAsDefault)
                .build();

        Resume saved = resumeRepository.save(resume);
        recalculateProfileScoreIfPresent(userId);

        return mapper.toResumeResponse(saved);
    }

    public ResumeResponse setDefaultResume(Long userId, Long resumeId) {
        Resume target = resumeRepository.findByIdAndUserIdAndDeletedAtIsNull(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));

        List<Resume> existing = resumeRepository.findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId);
        for (Resume item : existing) {
            boolean shouldBeDefault = item.getId().equals(resumeId);
            if (item.isDefault() != shouldBeDefault) {
                item.setDefault(shouldBeDefault);
                resumeRepository.save(item);
            }
        }

        target.setDefault(true);
        return mapper.toResumeResponse(resumeRepository.save(target));
    }

    public void deleteResume(Long userId, Long resumeId) {
        Resume resume = resumeRepository.findByIdAndUserIdAndDeletedAtIsNull(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));

        resume.setDeletedAt(Instant.now());
        resume.setDefault(false);
        resumeRepository.save(resume);

        recalculateProfileScoreIfPresent(userId);
    }

    @Transactional(readOnly = true)
    public ResumeDownload downloadResume(Long resumeId, Long requesterUserId, RoleType requesterRole) {
        Resume resume = resumeRepository.findByIdAndDeletedAtIsNull(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));

        boolean isOwner = resume.getUser().getId().equals(requesterUserId);
        boolean isAdmin = requesterRole == RoleType.ADMIN;
        boolean policyGranted = accessPolicies.stream()
                .anyMatch(policy -> policy.canDownload(resume, requesterUserId, requesterRole));

        if (!isOwner && !isAdmin && !policyGranted) {
            throw new AccessDeniedException("You are not authorized to access this resume");
        }

        Resource resource = fileStorageService.loadAsResource(resume.getStorageKey());
        return new ResumeDownload(
                resource,
                resume.getOriginalFilename(),
                resume.getContentType(),
                resume.getFileSizeBytes()
        );
    }

    private void recalculateProfileScoreIfPresent(Long userId) {
        applicantProfileRepository.findByUserIdAndDeletedAtIsNull(userId)
                .ifPresent(profile -> {
                    completenessCalculator.calculateAndUpdate(profile);
                    applicantProfileRepository.save(profile);
                });
    }

    public record ResumeDownload(
            Resource resource,
            String originalFilename,
            String contentType,
            long fileSizeBytes
    ) {
    }
}
