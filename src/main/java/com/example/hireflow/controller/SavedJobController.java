package com.example.hireflow.controller;

import com.example.hireflow.dto.savedjob.SavedJobResponse;
import com.example.hireflow.security.CustomUserDetails;
import com.example.hireflow.service.SavedJobService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/applicants/me/saved-jobs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('APPLICANT')")
public class SavedJobController {

    private final SavedJobService savedJobService;

    @GetMapping
    public ResponseEntity<Page<SavedJobResponse>> listSavedJobs(
            Authentication authentication,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(savedJobService.listSavedJobs(getUserId(authentication), pageable));
    }

    @PutMapping("/{jobId}")
    public ResponseEntity<SavedJobResponse> saveJob(
            Authentication authentication,
            @PathVariable Long jobId
    ) {
        return ResponseEntity.ok(savedJobService.saveJob(getUserId(authentication), jobId));
    }

    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> unsaveJob(
            Authentication authentication,
            @PathVariable Long jobId
    ) {
        savedJobService.unsaveJob(getUserId(authentication), jobId);
        return ResponseEntity.noContent().build();
    }

    private Long getUserId(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return userDetails.getUserId();
    }
}
