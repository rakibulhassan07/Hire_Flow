package com.example.hireflow.controller;

import com.example.hireflow.dto.job.CategoryCreateRequest;
import com.example.hireflow.dto.job.JobCategoryResponse;
import com.example.hireflow.dto.job.JobModerationRequest;
import com.example.hireflow.dto.job.JobProviderResponse;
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
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminJobController {

    private final JobService jobService;

    @GetMapping("/jobs/pending")
    public ResponseEntity<Page<JobProviderResponse>> listPendingJobs(
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(jobService.listPendingJobs(pageable));
    }

    @PatchMapping("/jobs/{jobId}/moderation")
    public ResponseEntity<JobProviderResponse> moderateJob(
            Authentication authentication,
            @PathVariable Long jobId,
            @Valid @RequestBody JobModerationRequest request
    ) {
        return ResponseEntity.ok(jobService.moderateJob(getUserId(authentication), jobId, request));
    }

    @PostMapping("/jobs/categories")
    public ResponseEntity<JobCategoryResponse> createCategory(
            Authentication authentication,
            @Valid @RequestBody CategoryCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(jobService.createCategory(getUserId(authentication), request));
    }

    private Long getUserId(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return userDetails.getUserId();
    }
}
