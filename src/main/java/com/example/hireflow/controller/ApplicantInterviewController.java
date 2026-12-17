package com.example.hireflow.controller;

import com.example.hireflow.dto.interview.InterviewResponse;
import com.example.hireflow.security.CustomUserDetails;
import com.example.hireflow.service.InterviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/applicants/me/interviews")
@RequiredArgsConstructor
@PreAuthorize("hasRole('APPLICANT')")
public class ApplicantInterviewController {

    private final InterviewService interviewService;

    @GetMapping
    public ResponseEntity<List<InterviewResponse>> listMyInterviews(Authentication authentication) {
        return ResponseEntity.ok(interviewService.listApplicantInterviews(getUserId(authentication)));
    }

    @GetMapping("/{interviewId}")
    public ResponseEntity<InterviewResponse> getMyInterview(
            Authentication authentication,
            @PathVariable Long interviewId
    ) {
        return ResponseEntity.ok(interviewService.getApplicantInterview(getUserId(authentication), interviewId));
    }

    private Long getUserId(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return userDetails.getUserId();
    }
}
