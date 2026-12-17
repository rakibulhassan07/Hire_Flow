package com.example.hireflow.service;

import com.example.hireflow.dto.savedjob.SavedJobResponse;
import com.example.hireflow.entity.Job;
import com.example.hireflow.entity.SavedJob;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.JobStatus;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.exception.BadRequestException;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.mapper.JobMapper;
import com.example.hireflow.repository.JobRepository;
import com.example.hireflow.repository.SavedJobRepository;
import com.example.hireflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional
public class SavedJobService {

    private static final int MAX_PAGE_SIZE = 50;

    private final SavedJobRepository savedJobRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final JobMapper jobMapper;

    public SavedJobResponse saveJob(Long applicantUserId, Long jobId) {
        User applicant = userRepository.findById(applicantUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (applicant.getRole() != RoleType.APPLICANT) {
            throw new BadRequestException("Only applicants can save jobs");
        }

        Job job = jobRepository.findByIdAndDeletedAtIsNull(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));

        Instant now = Instant.now();
        if (job.getStatus() != JobStatus.PUBLISHED
                || (job.getApplicationDeadline() != null && !job.getApplicationDeadline().isAfter(now))) {
            throw new BadRequestException("Only active published jobs can be saved");
        }

        SavedJob existing = savedJobRepository.findByApplicantUserIdAndJobId(applicantUserId, jobId).orElse(null);
        if (existing != null) {
            return toResponse(existing);
        }

        SavedJob savedJob = SavedJob.builder()
                .applicantUser(applicant)
                .job(job)
                .build();

        try {
            savedJob = savedJobRepository.saveAndFlush(savedJob);
        } catch (DataIntegrityViolationException ex) {
            savedJob = savedJobRepository.findByApplicantUserIdAndJobId(applicantUserId, jobId)
                    .orElseThrow(() -> ex);
        }

        return toResponse(savedJob);
    }

    public void unsaveJob(Long applicantUserId, Long jobId) {
        SavedJob savedJob = savedJobRepository.findByApplicantUserIdAndJobId(applicantUserId, jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Saved job not found"));
        savedJobRepository.delete(savedJob);
    }

    @Transactional(readOnly = true)
    public Page<SavedJobResponse> listSavedJobs(Long applicantUserId, Pageable pageable) {
        Pageable bounded = PageRequest.of(
                Math.max(pageable.getPageNumber(), 0),
                Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );
        return savedJobRepository.findAllByApplicantUserIdAndJobDeletedAtIsNull(applicantUserId, bounded)
                .map(this::toResponse);
    }

    private SavedJobResponse toResponse(SavedJob savedJob) {
        return new SavedJobResponse(
                savedJob.getId(),
                jobMapper.toPublicResponse(savedJob.getJob()),
                savedJob.getCreatedAt()
        );
    }
}
