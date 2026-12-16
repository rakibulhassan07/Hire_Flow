package com.example.hireflow.controller;

import com.example.hireflow.dto.job.JobCreateRequest;
import com.example.hireflow.dto.job.JobProviderResponse;
import com.example.hireflow.dto.job.JobUpdateRequest;
import com.example.hireflow.security.CustomUserDetails;
import com.example.hireflow.service.JobService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/provider/jobs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('JOB_PROVIDER')")
public class ProviderJobController {

    private final JobService jobService;

    @PostMapping
    public ResponseEntity<JobProviderResponse> createJob(
            Authentication authentication,
            @Valid @RequestBody JobCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(jobService.createJob(getUserId(authentication), request));
    }

    @GetMapping
    public ResponseEntity<Page<JobProviderResponse>> listMyJobs(
            Authentication authentication,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(jobService.listMyJobs(getUserId(authentication), pageable));
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<JobProviderResponse> getMyJob(
            Authentication authentication,
            @PathVariable Long jobId
    ) {
        return ResponseEntity.ok(jobService.getMyJob(getUserId(authentication), jobId));
    }

    @PutMapping("/{jobId}")
    public ResponseEntity<JobProviderResponse> updateJob(
            Authentication authentication,
            @PathVariable Long jobId,
            @Valid @RequestBody JobUpdateRequest request
    ) {
        return ResponseEntity.ok(jobService.updateJob(getUserId(authentication), jobId, request));
    }

    @PostMapping("/{jobId}/publish")
    public ResponseEntity<JobProviderResponse> publishJob(
            Authentication authentication,
            @PathVariable Long jobId
    ) {
        return ResponseEntity.ok(jobService.publishJob(getUserId(authentication), jobId));
    }

    @PostMapping("/{jobId}/pause")
    public ResponseEntity<JobProviderResponse> pauseJob(
            Authentication authentication,
            @PathVariable Long jobId
    ) {
        return ResponseEntity.ok(jobService.pauseJob(getUserId(authentication), jobId));
    }

    @PostMapping("/{jobId}/close")
    public ResponseEntity<JobProviderResponse> closeJob(
            Authentication authentication,
            @PathVariable Long jobId
    ) {
        return ResponseEntity.ok(jobService.closeJob(getUserId(authentication), jobId));
    }

    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> archiveJob(
            Authentication authentication,
            @PathVariable Long jobId
    ) {
        jobService.archiveJob(getUserId(authentication), jobId);
        return ResponseEntity.noContent().build();
    }

    private Long getUserId(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return userDetails.getUserId();
    }
}
