package com.example.hireflow.service;

import com.example.hireflow.dto.job.*;
import com.example.hireflow.entity.*;
import com.example.hireflow.entity.type.EmploymentType;
import com.example.hireflow.entity.type.JobStatus;
import com.example.hireflow.entity.type.NotificationEventType;
import com.example.hireflow.entity.type.VerificationStatus;
import com.example.hireflow.entity.type.WorkplaceType;
import com.example.hireflow.exception.BadRequestException;
import com.example.hireflow.exception.DuplicateResourceException;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.mapper.JobMapper;
import com.example.hireflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class JobService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "publishedAt",
            "salaryMax",
            "salaryMin",
            "applicationDeadline",
            "createdAt"
    );

    private final JobRepository jobRepository;
    private final JobCategoryRepository categoryRepository;
    private final SkillRepository skillRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final JobMapper jobMapper;
    private final JobStatusTransitionPolicy transitionPolicy;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditLogService auditLogService;

    public JobProviderResponse createJob(Long providerUserId, JobCreateRequest request) {
        Company company = companyRepository.findByOwnerUserIdAndDeletedAtIsNull(providerUserId)
                .orElseThrow(() -> new BadRequestException("Create a company profile before posting jobs"));
        User creator = userRepository.findById(providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        validateRangesAndDeadline(
                request.salaryMin(),
                request.salaryMax(),
                request.minExperienceYears(),
                request.maxExperienceYears(),
                request.applicationDeadline()
        );

        JobCategory category = resolveCategory(request.categoryId());
        String slug = generateUniqueJobSlug(request.title());

        Job job = Job.builder()
                .company(company)
                .createdByUser(creator)
                .category(category)
                .title(request.title().trim())
                .slug(slug)
                .description(request.description().trim())
                .responsibilities(trimOrNull(request.responsibilities()))
                .requirements(trimOrNull(request.requirements()))
                .qualifications(trimOrNull(request.qualifications()))
                .employmentType(request.employmentType())
                .workplaceType(request.workplaceType())
                .minExperienceYears(request.minExperienceYears())
                .maxExperienceYears(request.maxExperienceYears())
                .salaryMin(request.salaryMin())
                .salaryMax(request.salaryMax())
                .salaryCurrency(normalizeCurrency(request.salaryCurrency()))
                .salaryVisible(request.salaryVisible() == null || request.salaryVisible())
                .location(request.location().trim())
                .vacancies(request.vacancies() != null ? request.vacancies() : 1)
                .applicationDeadline(request.applicationDeadline())
                .status(JobStatus.DRAFT)
                .build();

        attachSkills(job, request.skills());
        return jobMapper.toProviderResponse(jobRepository.save(job));
    }

    @Transactional(readOnly = true)
    public Page<JobProviderResponse> listMyJobs(Long providerUserId, Pageable pageable) {
        Pageable bounded = PageRequest.of(pageable.getPageNumber(), Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return jobRepository.findAllByCreatedByUserIdAndDeletedAtIsNull(providerUserId, bounded)
                .map(jobMapper::toProviderResponse);
    }

    @Transactional(readOnly = true)
    public JobProviderResponse getMyJob(Long providerUserId, Long jobId) {
        Job job = getOwnedJob(providerUserId, jobId);
        return jobMapper.toProviderResponse(job);
    }

    public JobProviderResponse updateJob(Long providerUserId, Long jobId, JobUpdateRequest request) {
        Job job = getOwnedJob(providerUserId, jobId);
        transitionPolicy.validateEditable(job);

        validateRangesAndDeadline(
                request.salaryMin(),
                request.salaryMax(),
                request.minExperienceYears(),
                request.maxExperienceYears(),
                request.applicationDeadline()
        );

        job.setCategory(resolveCategory(request.categoryId()));
        job.setTitle(request.title().trim());
        job.setDescription(request.description().trim());
        job.setResponsibilities(trimOrNull(request.responsibilities()));
        job.setRequirements(trimOrNull(request.requirements()));
        job.setQualifications(trimOrNull(request.qualifications()));
        job.setEmploymentType(request.employmentType());
        job.setWorkplaceType(request.workplaceType());
        job.setMinExperienceYears(request.minExperienceYears());
        job.setMaxExperienceYears(request.maxExperienceYears());
        job.setSalaryMin(request.salaryMin());
        job.setSalaryMax(request.salaryMax());
        job.setSalaryCurrency(normalizeCurrency(request.salaryCurrency()));
        if (request.salaryVisible() != null) {
            job.setSalaryVisible(request.salaryVisible());
        }
        job.setLocation(request.location().trim());
        job.setVacancies(request.vacancies() != null ? request.vacancies() : job.getVacancies());
        job.setApplicationDeadline(request.applicationDeadline());

        if (job.getStatus() == JobStatus.REJECTED) {
            job.setStatus(JobStatus.DRAFT);
            job.setModerationNote(null);
        }

        if (request.skills() != null) {
            job.getJobSkills().clear();
            jobRepository.flush();
            attachSkills(job, request.skills());
        }

        return jobMapper.toProviderResponse(jobRepository.save(job));
    }

    public JobProviderResponse publishJob(Long providerUserId, Long jobId) {
        Job job = getOwnedJob(providerUserId, jobId);
        Instant now = Instant.now();
        transitionPolicy.validateCanPublish(job, now);

        if (job.getCompany().getVerificationStatus() == VerificationStatus.VERIFIED) {
            job.setStatus(JobStatus.PUBLISHED);
            if (job.getPublishedAt() == null) {
                job.setPublishedAt(now);
            }
            job.setModerationNote(null);
        } else {
            job.setStatus(JobStatus.PENDING_REVIEW);
        }

        return jobMapper.toProviderResponse(jobRepository.save(job));
    }

    public JobProviderResponse pauseJob(Long providerUserId, Long jobId) {
        Job job = getOwnedJob(providerUserId, jobId);
        transitionPolicy.validateCanPause(job);
        job.setStatus(JobStatus.PAUSED);
        return jobMapper.toProviderResponse(jobRepository.save(job));
    }

    public JobProviderResponse closeJob(Long providerUserId, Long jobId) {
        Job job = getOwnedJob(providerUserId, jobId);
        transitionPolicy.validateCanClose(job);
        job.setStatus(JobStatus.CLOSED);
        return jobMapper.toProviderResponse(jobRepository.save(job));
    }

    public void archiveJob(Long providerUserId, Long jobId) {
        Job job = getOwnedJob(providerUserId, jobId);
        job.setDeletedAt(Instant.now());
        job.setStatus(JobStatus.CLOSED);
        jobRepository.save(job);
    }

    // --- Public Discovery ---

    @Transactional(readOnly = true)
    public Page<JobPublicResponse> searchPublicJobs(
            String keyword,
            String location,
            Long categoryId,
            String categorySlug,
            EmploymentType employmentType,
            WorkplaceType workplaceType,
            Integer maxExperience,
            BigDecimal minSalary,
            Integer postedWithinDays,
            String skill,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        String effectiveSort = (sortBy == null || sortBy.isBlank()) ? "publishedAt" : sortBy.trim();
        if (!ALLOWED_SORT_FIELDS.contains(effectiveSort)) {
            throw new BadRequestException("Unsupported sort field: " + effectiveSort);
        }

        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(boundedPage, boundedSize, Sort.by(direction, effectiveSort));

        Specification<Job> spec = JobSpecification.publicSearch(
                keyword,
                location,
                categoryId,
                categorySlug,
                employmentType,
                workplaceType,
                maxExperience,
                minSalary,
                postedWithinDays,
                skill,
                Instant.now()
        );

        return jobRepository.findAll(spec, pageable).map(jobMapper::toPublicResponse);
    }

    @Transactional(readOnly = true)
    public JobPublicResponse getPublicJob(String jobIdOrSlug) {
        Job job;
        if (jobIdOrSlug != null && jobIdOrSlug.matches("\\d+")) {
            job = jobRepository.findByIdAndDeletedAtIsNull(Long.parseLong(jobIdOrSlug))
                    .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        } else {
            job = jobRepository.findBySlugAndDeletedAtIsNull(jobIdOrSlug)
                    .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        }

        Instant now = Instant.now();
        if (job.getStatus() != JobStatus.PUBLISHED
                || (job.getApplicationDeadline() != null && !job.getApplicationDeadline().isAfter(now))) {
            throw new ResourceNotFoundException("Job not found");
        }

        return jobMapper.toPublicResponse(job);
    }

    @Transactional(readOnly = true)
    public List<JobCategoryResponse> listActiveCategories() {
        return categoryRepository.findAllByIsActiveTrueOrderByNameAsc()
                .stream()
                .map(jobMapper::toCategoryResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SkillTaxonomyResponse> listSkills() {
        return skillRepository.findAllByOrderByNameAsc()
                .stream()
                .map(jobMapper::toSkillResponse)
                .toList();
    }

    // --- Admin Moderation & Taxonomy ---

    @Transactional(readOnly = true)
    public Page<JobProviderResponse> listPendingJobs(Pageable pageable) {
        Pageable bounded = PageRequest.of(pageable.getPageNumber(), Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.ASC, "createdAt"));
        return jobRepository.findAllByStatusAndDeletedAtIsNull(JobStatus.PENDING_REVIEW, bounded)
                .map(jobMapper::toProviderResponse);
    }

    public JobProviderResponse moderateJob(Long adminUserId, Long jobId, JobModerationRequest request) {
        Job job = jobRepository.findByIdAndDeletedAtIsNull(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));

        JobStatus previous = job.getStatus();
        String note = trimOrNull(request.moderationNote());
        transitionPolicy.validateAdminModeration(job, request.status(), note);

        job.setStatus(request.status());
        job.setModerationNote(note);
        if (request.status() == JobStatus.PUBLISHED && job.getPublishedAt() == null) {
            job.setPublishedAt(Instant.now());
        }

        Job saved = jobRepository.saveAndFlush(job);

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("previousStatus", previous.name());
        meta.put("newStatus", request.status().name());
        if (note != null) {
            meta.put("moderationNote", note);
        }
        auditLogService.record(adminUserId, "JOB_MODERATION_DECISION", "JOB", saved.getId(), meta, null);

        if (request.status() == JobStatus.PUBLISHED || request.status() == JobStatus.REJECTED) {
            NotificationEventType eventType = request.status() == JobStatus.PUBLISHED
                    ? NotificationEventType.JOB_APPROVED
                    : NotificationEventType.JOB_REJECTED;
            String title = request.status() == JobStatus.PUBLISHED
                    ? "Job approved: " + saved.getTitle()
                    : "Job rejected: " + saved.getTitle();
            String msg = request.status() == JobStatus.PUBLISHED
                    ? "Your job posting '" + saved.getTitle() + "' is now published."
                    : "Your job posting '" + saved.getTitle() + "' was rejected"
                    + (note != null ? ": " + note : ".");
            eventPublisher.publishEvent(new NotificationDomainEvent(
                    saved.getCreatedByUser().getId(),
                    eventType,
                    title,
                    msg,
                    "JOB",
                    saved.getId(),
                    "job-mod:" + saved.getId() + ":v" + saved.getVersion(),
                    true
            ));
        }

        return jobMapper.toProviderResponse(saved);
    }

    public JobCategoryResponse createCategory(Long adminUserId, CategoryCreateRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Category already exists: " + name);
        }
        String baseSlug = SlugUtil.toSlug(name);
        String slug = baseSlug;
        int suffix = 2;
        while (categoryRepository.existsBySlug(slug)) {
            slug = baseSlug + "-" + suffix++;
        }

        JobCategory category = JobCategory.builder()
                .name(name)
                .slug(slug)
                .isActive(true)
                .build();
        JobCategory saved = categoryRepository.save(category);
        auditLogService.record(
                adminUserId,
                "CATEGORY_CREATED",
                "JOB_CATEGORY",
                saved.getId(),
                Map.of("name", saved.getName(), "slug", saved.getSlug()),
                null
        );
        return jobMapper.toCategoryResponse(saved);
    }

    private Job getOwnedJob(Long providerUserId, Long jobId) {
        return jobRepository.findByIdAndCreatedByUserIdAndDeletedAtIsNull(jobId, providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
    }

    private JobCategory resolveCategory(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        JobCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Job category not found"));
        if (!category.isActive()) {
            throw new BadRequestException("Job category is not active");
        }
        return category;
    }

    private void validateRangesAndDeadline(
            BigDecimal salaryMin,
            BigDecimal salaryMax,
            Integer minExp,
            Integer maxExp,
            Instant deadline
    ) {
        if (salaryMin != null && salaryMax != null && salaryMax.compareTo(salaryMin) < 0) {
            throw new BadRequestException("Maximum salary must be greater than or equal to minimum salary");
        }
        if (minExp != null && maxExp != null && maxExp < minExp) {
            throw new BadRequestException("Maximum experience must be greater than or equal to minimum experience");
        }
        if (deadline != null && !deadline.isAfter(Instant.now())) {
            throw new BadRequestException("Application deadline must be in the future");
        }
    }

    private void attachSkills(Job job, List<String> skillNames) {
        if (skillNames == null || skillNames.isEmpty()) {
            return;
        }
        Set<String> seen = new LinkedHashSet<>();
        for (String raw : skillNames) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String trimmed = raw.trim();
            String key = trimmed.toLowerCase(Locale.ROOT);
            if (!seen.add(key)) {
                continue;
            }
            Skill skill = skillRepository.findByNameIgnoreCase(trimmed)
                    .orElseGet(() -> createSkill(trimmed));
            job.getJobSkills().add(JobSkill.builder()
                    .job(job)
                    .skill(skill)
                    .isRequired(true)
                    .build());
        }
    }

    private Skill createSkill(String name) {
        String baseSlug = SlugUtil.toSlug(name);
        String slug = baseSlug;
        int suffix = 2;
        while (skillRepository.existsBySlug(slug)) {
            slug = baseSlug + "-" + suffix++;
        }
        return skillRepository.save(Skill.builder().name(name).slug(slug).build());
    }

    private String generateUniqueJobSlug(String title) {
        String base = SlugUtil.toSlug(title);
        if (base.length() > 210) {
            base = base.substring(0, 210);
        }
        String candidate = base;
        int suffix = 2;
        while (jobRepository.existsBySlug(candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    private String normalizeCurrency(String currency) {
        return (currency == null || currency.isBlank()) ? "BDT" : currency.trim().toUpperCase(Locale.ROOT);
    }

    private String trimOrNull(String value) {
        return value != null && !value.isBlank() ? value.trim() : null;
    }
}
