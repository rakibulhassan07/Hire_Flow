package com.example.hireflow.controller;

import com.example.hireflow.dto.interview.InterviewCreateRequest;
import com.example.hireflow.dto.interview.InterviewResponse;
import com.example.hireflow.dto.interview.InterviewUpdateRequest;
import com.example.hireflow.security.CustomUserDetails;
import com.example.hireflow.service.InterviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/provider")
@RequiredArgsConstructor
@PreAuthorize("hasRole('JOB_PROVIDER')")
public class ProviderInterviewController {

    private final InterviewService interviewService;

    @PostMapping("/applications/{applicationId}/interviews")
    public ResponseEntity<InterviewResponse> scheduleInterview(
            Authentication authentication,
            @PathVariable Long applicationId,
            @Valid @RequestBody InterviewCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(interviewService.scheduleInterview(getUserId(authentication), applicationId, request));
    }

    @GetMapping("/applications/{applicationId}/interviews")
    public ResponseEntity<List<InterviewResponse>> listApplicationInterviews(
            Authentication authentication,
            @PathVariable Long applicationId
    ) {
        return ResponseEntity.ok(interviewService.listProviderApplicationInterviews(
                getUserId(authentication),
                applicationId
        ));
    }

    @GetMapping("/interviews/{interviewId}")
    public ResponseEntity<InterviewResponse> getInterview(
            Authentication authentication,
            @PathVariable Long interviewId
    ) {
        return ResponseEntity.ok(interviewService.getProviderInterview(getUserId(authentication), interviewId));
    }

    @PatchMapping("/interviews/{interviewId}")
    public ResponseEntity<InterviewResponse> updateInterview(
            Authentication authentication,
            @PathVariable Long interviewId,
            @Valid @RequestBody InterviewUpdateRequest request
    ) {
        return ResponseEntity.ok(interviewService.updateInterview(
                getUserId(authentication),
                interviewId,
                request
        ));
    }

    private Long getUserId(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return userDetails.getUserId();
    }
}
