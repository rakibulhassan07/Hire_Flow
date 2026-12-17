package com.example.hireflow.controller;

import com.example.hireflow.dto.application.ApplicationNotesUpdateRequest;
import com.example.hireflow.dto.application.ApplicationProviderResponse;
import com.example.hireflow.dto.application.ApplicationStatusUpdateRequest;
import com.example.hireflow.entity.type.ApplicationStatus;
import com.example.hireflow.security.CustomUserDetails;
import com.example.hireflow.service.ApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/provider")
@RequiredArgsConstructor
@PreAuthorize("hasRole('JOB_PROVIDER')")
public class ProviderApplicationController {

    private final ApplicationService applicationService;

    @GetMapping("/jobs/{jobId}/applications")
    public ResponseEntity<Page<ApplicationProviderResponse>> listJobApplications(
            Authentication authentication,
            @PathVariable Long jobId,
            @RequestParam(required = false) ApplicationStatus status,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(applicationService.listJobApplications(
                getUserId(authentication),
                jobId,
                status,
                pageable
        ));
    }

    @GetMapping("/applications/{applicationId}")
    public ResponseEntity<ApplicationProviderResponse> getApplicationDetail(
            Authentication authentication,
            @PathVariable Long applicationId
    ) {
        return ResponseEntity.ok(applicationService.getProviderApplication(getUserId(authentication), applicationId));
    }

    @PatchMapping("/applications/{applicationId}/status")
    public ResponseEntity<ApplicationProviderResponse> updateApplicationStatus(
            Authentication authentication,
            @PathVariable Long applicationId,
            @Valid @RequestBody ApplicationStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(applicationService.updateApplicationStatus(
                getUserId(authentication),
                applicationId,
                request
        ));
    }

    @PatchMapping("/applications/{applicationId}/notes")
    public ResponseEntity<ApplicationProviderResponse> updateInternalNotes(
            Authentication authentication,
            @PathVariable Long applicationId,
            @Valid @RequestBody ApplicationNotesUpdateRequest request
    ) {
        return ResponseEntity.ok(applicationService.updateInternalNotes(
                getUserId(authentication),
                applicationId,
                request
        ));
    }

    private Long getUserId(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return userDetails.getUserId();
    }
}
