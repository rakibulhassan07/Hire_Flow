package com.example.hireflow.controller;

import com.example.hireflow.dto.application.ApplicationApplicantResponse;
import com.example.hireflow.dto.application.ApplicationCreateRequest;
import com.example.hireflow.dto.application.ApplicationWithdrawRequest;
import com.example.hireflow.security.CustomUserDetails;
import com.example.hireflow.service.ApplicationService;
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
@RequestMapping("/api/v1/applicants/me/applications")
@RequiredArgsConstructor
@PreAuthorize("hasRole('APPLICANT')")
public class ApplicantApplicationController {

    private final ApplicationService applicationService;

    @PostMapping
    public ResponseEntity<ApplicationApplicantResponse> apply(
            Authentication authentication,
            @Valid @RequestBody ApplicationCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicationService.apply(getUserId(authentication), request));
    }

    @GetMapping
    public ResponseEntity<Page<ApplicationApplicantResponse>> listMyApplications(
            Authentication authentication,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(applicationService.listMyApplications(getUserId(authentication), pageable));
    }

    @GetMapping("/{applicationId}")
    public ResponseEntity<ApplicationApplicantResponse> getMyApplication(
            Authentication authentication,
            @PathVariable Long applicationId
    ) {
        return ResponseEntity.ok(applicationService.getMyApplication(getUserId(authentication), applicationId));
    }

    @PostMapping("/{applicationId}/withdraw")
    public ResponseEntity<ApplicationApplicantResponse> withdrawApplication(
            Authentication authentication,
            @PathVariable Long applicationId,
            @Valid @RequestBody(required = false) ApplicationWithdrawRequest request
    ) {
        return ResponseEntity.ok(applicationService.withdrawApplication(getUserId(authentication), applicationId, request));
    }

    private Long getUserId(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return userDetails.getUserId();
    }
}
