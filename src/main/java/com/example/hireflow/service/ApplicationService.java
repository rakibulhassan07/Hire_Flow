package com.example.hireflow.service;

import com.example.hireflow.dto.application.*;
import com.example.hireflow.entity.*;
import com.example.hireflow.entity.type.ApplicationStatus;
import com.example.hireflow.entity.type.JobStatus;
import com.example.hireflow.entity.type.NotificationEventType;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.exception.BadRequestException;
import com.example.hireflow.exception.DuplicateResourceException;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.mapper.ApplicationMapper;
import com.example.hireflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class ApplicationService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final JobRepository jobRepository;
    private final ResumeRepository resumeRepository;
    private final ApplicantProfileRepository applicantProfileRepository;
    private final UserRepository userRepository;
    private final ApplicationStatusTransitionPolicy transitionPolicy;
    private final ApplicationMapper applicationMapper;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditLogService auditLogService;

    public ApplicationApplicantResponse apply(Long applicantUserId, ApplicationCreateRequest request) {
        User applicant = getUserWithRole(applicantUserId, RoleType.APPLICANT, "Only applicants can apply for jobs");

        Job job = jobRepository.findByIdAndDeletedAtIsNull(request.jobId())
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));

        Instant now = Instant.now();
        if (job.getStatus() != JobStatus.PUBLISHED) {
            throw new BadRequestException("This job is not accepting applications");
        }
        if (job.getApplicationDeadline() != null && !job.getApplicationDeadline().isAfter(now)) {
            throw new BadRequestException("The application deadline for this job has passed");
        }
        if (applicationRepository.existsByJobIdAndApplicantUserId(job.getId(), applicantUserId)) {
            throw new DuplicateResourceException("You have already applied to this job");
        }

        Resume resume = resolveApplicantResume(applicantUserId, request.resumeId());
        String screeningAnswersJson = serializeScreeningAnswers(request.screeningAnswers());

        Application application = Application.builder()
                .job(job)
                .applicantUser(applicant)
                .resume(resume)
                .resumeFilenameSnapshot(resume.getOriginalFilename())
                .coverLetter(trimOrNull(request.coverLetter()))
                .screeningAnswersJson(screeningAnswersJson)
                .status(ApplicationStatus.SUBMITTED)
                .build();

        Application saved;
        try {
            saved = applicationRepository.saveAndFlush(application);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateResourceException("You have already applied to this job");
        }

        ApplicationStatusHistory initialHistory = ApplicationStatusHistory.builder()
                .application(saved)
                .fromStatus(null)
                .toStatus(ApplicationStatus.SUBMITTED)
                .changedByUser(applicant)
                .reason("Application submitted")
                .build();
        historyRepository.save(initialHistory);

        eventPublisher.publishEvent(new NotificationDomainEvent(
                applicant.getId(),
                NotificationEventType.APPLICATION_SUBMITTED,
                "Application submitted for " + job.getTitle(),
                "Your application for " + job.getTitle() + " at " + job.getCompany().getName() + " has been submitted.",
                "APPLICATION",
                saved.getId(),
                "app-sub:" + saved.getId(),
                true
        ));
        eventPublisher.publishEvent(new NotificationDomainEvent(
                job.getCreatedByUser().getId(),
                NotificationEventType.NEW_APPLICATION_RECEIVED,
                "New application for " + job.getTitle(),
                applicant.getFirstName() + " " + applicant.getLastName() + " applied for " + job.getTitle() + ".",
                "APPLICATION",
                saved.getId(),
                "app-new:" + saved.getId(),
                true
        ));

        return toApplicantResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<ApplicationApplicantResponse> listMyApplications(Long applicantUserId, Pageable pageable) {
        Pageable bounded = PageRequest.of(
                Math.max(pageable.getPageNumber(), 0),
                Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "appliedAt")
        );
        return applicationRepository.findAllByApplicantUserId(applicantUserId, bounded)
                .map(this::toApplicantResponse);
    }

    @Transactional(readOnly = true)
    public ApplicationApplicantResponse getMyApplication(Long applicantUserId, Long applicationId) {
        Application application = applicationRepository.findByIdAndApplicantUserId(applicationId, applicantUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        return toApplicantResponse(application);
    }

    public ApplicationApplicantResponse withdrawApplication(
            Long applicantUserId,
            Long applicationId,
            ApplicationWithdrawRequest request
    ) {
        User applicant = getUserWithRole(applicantUserId, RoleType.APPLICANT, "Only applicants can withdraw applications");
        Application application = applicationRepository.findByIdAndApplicantUserId(applicationId, applicantUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        ApplicationStatus previous = application.getStatus();
        transitionPolicy.validateApplicantWithdrawal(previous);

        Instant now = Instant.now();
        application.setStatus(ApplicationStatus.WITHDRAWN);
        application.setWithdrawnAt(now);
        Application saved = applicationRepository.save(application);

        ApplicationStatusHistory history = ApplicationStatusHistory.builder()
                .application(saved)
                .fromStatus(previous)
                .toStatus(ApplicationStatus.WITHDRAWN)
                .changedByUser(applicant)
                .reason(request != null ? trimOrNull(request.reason()) : "Withdrawn by applicant")
                .build();
        historyRepository.save(history);

        return toApplicantResponse(saved);
    }

    // --- Provider Recruitment Pipeline ---

    @Transactional(readOnly = true)
    public Page<ApplicationProviderResponse> listJobApplications(
            Long providerUserId,
            Long jobId,
            ApplicationStatus statusFilter,
            Pageable pageable
    ) {
        jobRepository.findByIdAndCreatedByUserIdAndDeletedAtIsNull(jobId, providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));

        Pageable bounded = PageRequest.of(
                Math.max(pageable.getPageNumber(), 0),
                Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "appliedAt")
        );

        Page<Application> page = (statusFilter != null)
                ? applicationRepository.findAllByJobIdAndJobCreatedByUserIdAndStatus(jobId, providerUserId, statusFilter, bounded)
                : applicationRepository.findAllByJobIdAndJobCreatedByUserId(jobId, providerUserId, bounded);

        return page.map(this::toProviderResponse);
    }

    @Transactional(readOnly = true)
    public ApplicationProviderResponse getProviderApplication(Long providerUserId, Long applicationId) {
        Application application = applicationRepository.findByIdAndJobCreatedByUserId(applicationId, providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        return toProviderResponse(application);
    }

    public ApplicationProviderResponse updateApplicationStatus(
            Long providerUserId,
            Long applicationId,
            ApplicationStatusUpdateRequest request
    ) {
        User provider = getUserWithRole(providerUserId, RoleType.JOB_PROVIDER, "Only job providers can update application status");
        Application application = applicationRepository.findByIdAndJobCreatedByUserId(applicationId, providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        ApplicationStatus previous = application.getStatus();
        transitionPolicy.validateProviderTransition(previous, request.status());

        application.setStatus(request.status());
        Application saved = applicationRepository.save(application);

        ApplicationStatusHistory history = ApplicationStatusHistory.builder()
                .application(saved)
                .fromStatus(previous)
                .toStatus(request.status())
                .changedByUser(provider)
                .reason(trimOrNull(request.reason()))
                .build();
        ApplicationStatusHistory savedHistory = historyRepository.save(history);

        auditLogService.record(
                providerUserId,
                "APPLICATION_STATUS_CHANGED",
                "APPLICATION",
                saved.getId(),
                Map.of("fromStatus", previous.name(), "toStatus", request.status().name()),
                null
        );

        eventPublisher.publishEvent(new NotificationDomainEvent(
                saved.getApplicantUser().getId(),
                NotificationEventType.APPLICATION_STATUS_CHANGED,
                "Application status updated: " + saved.getJob().getTitle(),
                "Your application status changed from " + previous + " to " + request.status() + ".",
                "APPLICATION",
                saved.getId(),
                "app-status:" + saved.getId() + ":h" + savedHistory.getId(),
                true
        ));

        return toProviderResponse(saved);
    }

    public ApplicationProviderResponse updateInternalNotes(
            Long providerUserId,
            Long applicationId,
            ApplicationNotesUpdateRequest request
    ) {
        Application application = applicationRepository.findByIdAndJobCreatedByUserId(applicationId, providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        application.setProviderInternalNotes(trimOrNull(request.internalNotes()));
        Application saved = applicationRepository.save(application);

        return toProviderResponse(saved);
    }

    private Resume resolveApplicantResume(Long applicantUserId, Long resumeId) {
        if (resumeId != null) {
            return resumeRepository.findByIdAndUserIdAndDeletedAtIsNull(resumeId, applicantUserId)
                    .orElseThrow(() -> new BadRequestException("Selected resume not found for this applicant"));
        }
        List<Resume> resumes = resumeRepository.findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(applicantUserId);
        return resumes.stream()
                .filter(Resume::isDefault)
                .findFirst()
                .orElseGet(() -> resumes.stream()
                        .findFirst()
                        .orElseThrow(() -> new BadRequestException("Please upload a resume before applying")));
    }

    private String serializeScreeningAnswers(Map<String, String> answers) {
        if (answers == null || answers.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(answers);
        } catch (Exception ex) {
            throw new BadRequestException("Invalid screening answers format");
        }
    }

    private ApplicationApplicantResponse toApplicantResponse(Application app) {
        List<ApplicationStatusHistoryResponse> history = historyRepository
                .findAllByApplicationIdOrderByChangedAtAsc(app.getId())
                .stream()
                .map(applicationMapper::toHistoryResponse)
                .toList();
        return applicationMapper.toApplicantResponse(app, history);
    }

    private ApplicationProviderResponse toProviderResponse(Application app) {
        ApplicantProfile profile = applicantProfileRepository
                .findByUserIdAndDeletedAtIsNull(app.getApplicantUser().getId())
                .orElse(null);
        List<ApplicationStatusHistoryResponse> history = historyRepository
                .findAllByApplicationIdOrderByChangedAtAsc(app.getId())
                .stream()
                .map(applicationMapper::toHistoryResponse)
                .toList();
        return applicationMapper.toProviderResponse(app, profile, history);
    }

    private User getUserWithRole(Long userId, RoleType expectedRole, String errorMessage) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() != expectedRole) {
            throw new BadRequestException(errorMessage);
        }
        return user;
    }

    private String trimOrNull(String value) {
        return value != null && !value.isBlank() ? value.trim() : null;
    }
}
