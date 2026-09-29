package com.example.hireflow.controller;

import com.example.hireflow.dto.applicant.ApplicantProfileCreateRequest;
import com.example.hireflow.dto.applicant.ApplicantProfileResponse;
import com.example.hireflow.dto.applicant.ApplicantProfileUpdateRequest;
import com.example.hireflow.service.ApplicantService;
import com.example.hireflow.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/applicants")
@RequiredArgsConstructor
@PreAuthorize("hasRole('APPLICANT')")
public class ApplicantController {

    private final ApplicantService applicantService;

    @PostMapping("/me/profile")
    public ResponseEntity<ApplicantProfileResponse> createProfile(
            Authentication authentication,
            @Valid @RequestBody ApplicantProfileCreateRequest request
    ) {

        Long userId = getUserId(authentication);

        ApplicantProfileResponse response =
                applicantService.createProfile(
                        userId,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/me/profile")
    public ResponseEntity<ApplicantProfileResponse> getMyProfile(
            Authentication authentication
    ) {

        Long userId = getUserId(authentication);

        return ResponseEntity.ok(
                applicantService.getMyProfile(userId)
        );
    }

    @PutMapping("/me/profile")
    public ResponseEntity<ApplicantProfileResponse> updateProfile(
            Authentication authentication,
            @Valid @RequestBody ApplicantProfileUpdateRequest request
    ) {

        Long userId = getUserId(authentication);

        return ResponseEntity.ok(
                applicantService.updateProfile(
                        userId,
                        request
                )
        );
    }

    @DeleteMapping("/me/profile")
    public ResponseEntity<Void> deleteProfile(
            Authentication authentication
    ) {

        Long userId = getUserId(authentication);

        applicantService.deleteProfile(userId);

        return ResponseEntity.noContent().build();
    }

    private Long getUserId(Authentication authentication) {
        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();
        return userDetails.getUserId();
    }
}